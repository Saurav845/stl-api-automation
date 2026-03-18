package com.sportstech.api.utils;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A RestAssured filter that measures each API call's response time and
 * attaches a formatted performance summary to the Allure report as an
 * attachment under the active test step.
 *
 * <p>
 * Usage: Added automatically to every request via {@code BaseClient}.
 */
public class ApiPerformanceListener implements Filter {

    /** Thread-local accumulator so parallel tests don't share state. */
    private static final ThreadLocal<List<String>> LATENCY_LOG = ThreadLocal.withInitial(ArrayList::new);

    /**
     * Clear the accumulated log for the current thread.
     * Call this at the start of each test if you want a fresh summary.
     */
    public static void clearLog() {
        LATENCY_LOG.get().clear();
    }

    /**
     * Attach the accumulated performance summary to the current Allure test
     * as a plain-text attachment. Call this at the end of each test.
     */
    public static void attachSummary() {
        List<String> lines = LATENCY_LOG.get();
        if (lines.isEmpty())
            return;

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s  %-7s  %-6s  %s%n",
                "Method", "Status", "Time", "Endpoint"));
        sb.append("-".repeat(70)).append("\n");
        for (String line : lines) {
            sb.append(line).append("\n");
        }

        // Create P95 numeric list for summary row
        List<Long> numericLatencies = new ArrayList<>();
        for (String line : lines) {
            try {
                // Each line format: "POST 200 243ms /path"
                String[] parts = line.trim().split("\\s+");
                // latency is 3rd token, e.g. "243ms"
                String latencyToken = parts[2].replace("ms", "");
                numericLatencies.add(Long.parseLong(latencyToken));
            } catch (Exception ignored) {
                /* skip malformed */ }
        }
        if (!numericLatencies.isEmpty()) {
            Collections.sort(numericLatencies);
            long p95 = LatencyMonitor.calculateP95(numericLatencies);
            long avg = numericLatencies.stream().mapToLong(Long::longValue).sum()
                    / numericLatencies.size();
            long max = numericLatencies.get(numericLatencies.size() - 1);
            sb.append("-".repeat(70)).append("\n");
            sb.append(String.format("Total calls: %d  |  Avg: %dms  |  P95: %dms  |  Max: %dms%n",
                    numericLatencies.size(), avg, p95, max));
        }

        final String content = sb.toString();
        Allure.addAttachment("API Performance Summary", "text/plain", content, ".txt");
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
            FilterableResponseSpecification responseSpec,
            FilterContext ctx) {
        long start = System.currentTimeMillis();
        Response response = ctx.next(requestSpec, responseSpec);
        long elapsed = System.currentTimeMillis() - start;

        String method = requestSpec.getMethod();
        String uri = requestSpec.getURI();
        int status = response.statusCode();

        // Build a short one-line summary
        String line = String.format("%-8s  %-7d  %-6dms  %s",
                method, status, elapsed, uri);

        // Store in thread-local log
        LATENCY_LOG.get().add(line);

        // Attach individual step attachment for immediate Allure visibility
        String attachContent = String.format(
                "Endpoint : %s %s%n" +
                        "Status   : %d%n" +
                        "Duration : %d ms%n",
                method, uri, status, elapsed);
        Allure.addAttachment("API Call: " + method + " " + extractPath(uri),
                "text/plain", attachContent, ".txt");

        return response;
    }

    /** Strips scheme + host so the attachment name stays short. */
    private String extractPath(String uri) {
        try {
            java.net.URL url = new java.net.URL(uri);
            String path = url.getPath();
            // Truncate long paths to 60 chars for readable attachment names
            return path.length() > 60 ? path.substring(0, 57) + "..." : path;
        } catch (Exception e) {
            return uri.length() > 60 ? uri.substring(0, 57) + "..." : uri;
        }
    }
}
