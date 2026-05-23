package com.sportstech.api.addon.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportstech.api.config.ConfigLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

public final class FitbotDashboardManager {

    private static final Logger log = LoggerFactory.getLogger(FitbotDashboardManager.class);
    private static final String DASHBOARD_ROOT = "dashboard/fitbot/";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final FitbotDashboardManager INSTANCE = new FitbotDashboardManager();

    private final AtomicBoolean suiteStarted = new AtomicBoolean(false);
    private final AtomicBoolean browserOpened = new AtomicBoolean(false);
    private final AtomicBoolean startupFailed = new AtomicBoolean(false);
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicLong suiteStartedAtMillis = new AtomicLong();
    private final AtomicLong cumulativeDurationMillis = new AtomicLong();
    private final AtomicInteger passedCount = new AtomicInteger();
    private final AtomicInteger failedCount = new AtomicInteger();
    private final AtomicInteger skippedCount = new AtomicInteger();
    private final AtomicInteger totalExecuted = new AtomicInteger();
    private final AtomicInteger http2xxCount = new AtomicInteger();
    private final AtomicInteger http4xxCount = new AtomicInteger();
    private final AtomicInteger http5xxCount = new AtomicInteger();
    private final AtomicInteger slaBreachCount = new AtomicInteger();
    private final ConcurrentHashMap<String, String> runningTests = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> runningTestStartedAt = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> failureCountsByGroup = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> endpointCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> endpointSlowestDurations = new ConcurrentHashMap<>();
    private final java.util.Set<String> seenTests = ConcurrentHashMap.newKeySet();
    private final java.util.Set<String> registeredTestClasses = ConcurrentHashMap.newKeySet();
    private final AtomicInteger expectedTotalTests = new AtomicInteger();
    private final AtomicReference<String> slowestTestName = new AtomicReference<>("No completed tests");
    private final AtomicLong slowestTestDurationMillis = new AtomicLong();
    private final AtomicReference<String> currentEndpoint = new AtomicReference<>("Waiting for API calls...");
    private final AtomicReference<String> slowestEndpointName = new AtomicReference<>("No API calls yet");
    private final AtomicLong slowestEndpointDurationMillis = new AtomicLong();
    private final AtomicReference<String> latestSlaWarning = new AtomicReference<>("");
    private final ArrayDeque<FitbotDashboardActivity> recentActivities = new ArrayDeque<>();
    private final ArrayDeque<Long> recentDurations = new ArrayDeque<>();
    private final AtomicReference<String> suiteName = new AtomicReference<>("JUnit Test Run");
    private final AtomicReference<String> currentTest = new AtomicReference<>("Waiting for tests...");
    private final AtomicReference<String> latestFailureMessage = new AtomicReference<>("");
    private final AtomicReference<String> reportUrl = new AtomicReference<>("");
    private final AtomicReference<String> bugReportUrl = new AtomicReference<>("");
    private final AtomicReference<FitbotDashboardStatus> status = new AtomicReference<>(FitbotDashboardStatus.IDLE);
    private final AtomicReference<FitbotDashboardEventType> lastEvent = new AtomicReference<>(FitbotDashboardEventType.SUITE_FINISHED);
    private final CopyOnWriteArrayList<SseClient> clients = new CopyOnWriteArrayList<>();

    private volatile HttpServer server;
    private volatile String dashboardUrl;

    private FitbotDashboardManager() {
    }

    public static FitbotDashboardManager getInstance() {
        return INSTANCE;
    }

    public static boolean isEnabled() {
        return Boolean.parseBoolean(resolveSetting("dashboard.enabled", "false"));
    }

    public synchronized void ensureStarted() {
        if (!isEnabled() || server != null || startupFailed.get()) {
            return;
        }

        int port = Integer.parseInt(resolveSetting("dashboard.port", "8585"));
        String host = resolveSetting("dashboard.host", "127.0.0.1");

        try {
            server = HttpServer.create(new InetSocketAddress(host, port), 0);
            server.createContext("/", new StaticFileHandler("index.html", "text/html; charset=UTF-8"));
            server.createContext("/styles.css", new StaticFileHandler("styles.css", "text/css; charset=UTF-8"));
            server.createContext("/app.js", new StaticFileHandler("app.js", "application/javascript; charset=UTF-8"));
            server.createContext("/fitbot-reference.png", new StaticFileHandler("fitbot-reference.png", "image/png"));
            server.createContext("/settings", new SettingsHandler());
            server.createContext("/events", new SseHandler());
            server.createContext("/token-validation-report/", new FileSystemReportHandler("target/token-validation-report/index.html", "text/html; charset=UTF-8"));
            server.createContext("/token-validation-report/index.html", new FileSystemReportHandler("target/token-validation-report/index.html", "text/html; charset=UTF-8"));
            server.createContext("/token-validation-report/execution-summary.json", new FileSystemReportHandler("target/token-validation-report/execution-summary.json", "application/json; charset=UTF-8"));
            server.createContext("/token-validation-report/bug-report.html", new FileSystemReportHandler("target/token-validation-report/bug-report.html", "text/html; charset=UTF-8"));
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            dashboardUrl = "http://" + host + ":" + port + "/";
            log.info("Fitbot dashboard available at {}", dashboardUrl);
        } catch (IOException e) {
            startupFailed.set(true);
            log.warn("Fitbot dashboard could not start on {}:{}; continuing without UI.", host, port, e);
        }
    }

    public void suiteStarted(String requestedSuiteName) {
        ensureStarted();
        if (!isEnabled() || server == null) {
            return;
        }

        suiteName.set(safeText(requestedSuiteName, "JUnit Test Run"));
        if (suiteStarted.compareAndSet(false, true)) {
            suiteStartedAtMillis.set(System.currentTimeMillis());
            status.set(FitbotDashboardStatus.IDLE);
            currentTest.set("Waiting for tests...");
            publish(FitbotDashboardEventType.SUITE_STARTED);
            maybeOpenBrowser();
        }
    }

    public void registerDiscoveredTests(String className, int testCount) {
        if (!isEnabled() || className == null || className.isBlank() || testCount <= 0) {
            return;
        }
        if (registeredTestClasses.add(className)) {
            expectedTotalTests.addAndGet(testCount);
        }
    }

    public void recordApiCall(String method, String endpoint, int statusCode, long durationMillis, boolean slaBreached, long thresholdMillis) {
        if (!isEnabled()) {
            return;
        }

        String safeEndpoint = safeText(endpoint, "Unknown endpoint");
        currentEndpoint.set(method + " " + safeEndpoint);
        endpointCounts.merge(safeEndpoint, 1, Integer::sum);
        endpointSlowestDurations.merge(safeEndpoint, durationMillis, Math::max);

        if (statusCode >= 200 && statusCode < 300) {
            http2xxCount.incrementAndGet();
        } else if (statusCode >= 400 && statusCode < 500) {
            http4xxCount.incrementAndGet();
        } else if (statusCode >= 500) {
            http5xxCount.incrementAndGet();
        }

        updateSlowestEndpoint(safeEndpoint, durationMillis);

        if (slaBreached) {
            slaBreachCount.incrementAndGet();
            latestSlaWarning.set(String.format("%s %s took %d ms (threshold %d ms)", method, safeEndpoint, durationMillis, thresholdMillis));
        }
    }

    public void suiteFinished() {
        if (!isEnabled() || !suiteStarted.get()) {
            return;
        }

        status.set(FitbotDashboardStatus.FINISHED);
        currentTest.set("Execution complete");
        publish(FitbotDashboardEventType.SUITE_FINISHED);
        keepAliveIfConfigured();
    }

    public void testStarted(String testId, String testName) {
        if (!isEnabled()) {
            return;
        }

        String resolvedTestName = safeText(testName, "Unknown test");
        seenTests.add(testId);
        runningTests.put(testId, resolvedTestName);
        runningTestStartedAt.put(testId, System.currentTimeMillis());
        currentTest.set(resolvedTestName);
        status.set(FitbotDashboardStatus.RUNNING);
        publish(FitbotDashboardEventType.TEST_STARTED);
    }

    public void testPassed(String testId, String testName) {
        if (!isEnabled()) {
            return;
        }

        seenTests.add(testId);
        runningTests.remove(testId);
        long durationMillis = completeDuration(testId);
        currentTest.set(safeText(testName, "Unknown test"));
        passedCount.incrementAndGet();
        totalExecuted.incrementAndGet();
        status.set(FitbotDashboardStatus.PASSED);
        registerCompletedTest(testName, "PASSED", durationMillis, "Completed cleanly");
        publish(FitbotDashboardEventType.TEST_PASSED);
        settleStatusIfNeeded();
    }

    public void testFailed(String testId, String testName, Throwable cause) {
        if (!isEnabled()) {
            return;
        }

        seenTests.add(testId);
        runningTests.remove(testId);
        long durationMillis = completeDuration(testId);
        currentTest.set(safeText(testName, "Unknown test"));
        failedCount.incrementAndGet();
        totalExecuted.incrementAndGet();
        String failureMessage = shortFailure(cause);
        latestFailureMessage.set(failureMessage);
        status.set(FitbotDashboardStatus.FAILED);
        registerFailureGroup(testName);
        registerCompletedTest(testName, "FAILED", durationMillis, failureMessage);
        publish(FitbotDashboardEventType.TEST_FAILED);
        settleStatusIfNeeded();
    }

    public void testSkipped(String testId, String testName, String reason) {
        if (!isEnabled()) {
            return;
        }

        seenTests.add(testId);
        runningTests.remove(testId);
        long durationMillis = completeDuration(testId);
        currentTest.set(safeText(testName, "Unknown test"));
        skippedCount.incrementAndGet();
        totalExecuted.incrementAndGet();
        if (reason != null && !reason.isBlank()) {
            latestFailureMessage.set(trim(reason));
        }
        status.set(FitbotDashboardStatus.SKIPPED);
        registerCompletedTest(testName, "SKIPPED", durationMillis, trim(reason == null ? "Skipped" : reason));
        publish(FitbotDashboardEventType.TEST_SKIPPED);
        settleStatusIfNeeded();
    }

    private void settleStatusIfNeeded() {
        if (!runningTests.isEmpty()) {
            String latestRunningTest = runningTests.values().stream().reduce((first, second) -> second).orElse("Running tests...");
            currentTest.set(latestRunningTest);
            status.set(FitbotDashboardStatus.RUNNING);
        }
    }

    private void maybeOpenBrowser() {
        boolean autoOpen = Boolean.parseBoolean(resolveSetting("dashboard.autoOpen", "true"));
        if (!autoOpen || dashboardUrl == null || !browserOpened.compareAndSet(false, true)) {
            if (dashboardUrl != null) {
                log.info("Fitbot dashboard URL: {}", dashboardUrl);
            }
            return;
        }

        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(dashboardUrl));
            } else {
                log.info("Desktop browse is not supported. Open {}", dashboardUrl);
            }
        } catch (Exception e) {
            log.info("Unable to auto-open Fitbot dashboard. Open {} manually.", dashboardUrl);
            log.debug("Auto-open failure", e);
        }
    }

    public String dashboardUrl() {
        ensureStarted();
        return dashboardUrl;
    }

    public void publishReportLinks(String reportPath, String bugReportPath) {
        if (!isEnabled()) {
            return;
        }
        ensureStarted();
        String base = dashboardUrl == null ? "" : dashboardUrl.replaceAll("/$", "");
        if (reportPath != null && !reportPath.isBlank()) {
            reportUrl.set(base.isBlank() ? reportPath : base + "/token-validation-report/");
        }
        if (bugReportPath != null && !bugReportPath.isBlank()) {
            bugReportUrl.set(base.isBlank() ? bugReportPath : base + "/token-validation-report/bug-report.html");
        }
        publish(FitbotDashboardEventType.SUITE_FINISHED);
    }

    private void publish(FitbotDashboardEventType eventType) {
        lastEvent.set(eventType);
        FitbotDashboardSnapshot snapshot = snapshot();
        String json;
        try {
            json = OBJECT_MAPPER.writeValueAsString(snapshot);
        } catch (Exception e) {
            log.warn("Failed to serialize Fitbot dashboard snapshot", e);
            return;
        }

        for (SseClient client : clients) {
            if (!client.send(json)) {
                clients.remove(client);
            }
        }
    }

    private FitbotDashboardSnapshot snapshot() {
        long now = System.currentTimeMillis();
        long startedAt = suiteStartedAtMillis.get();
        long elapsedMillis = startedAt == 0 ? 0 : Math.max(0, now - startedAt);
        long currentTestDurationMillis = resolveCurrentTestDuration(now);
        int discoveredTotal = Math.max(seenTests.size(), expectedTotalTests.get());
        int effectiveTotal = Math.max(discoveredTotal, totalExecuted.get() + runningTests.size());
        long averageDurationMillis = totalExecuted.get() == 0 ? 0 : cumulativeDurationMillis.get() / totalExecuted.get();
        long estimatedRemainingMillis = averageDurationMillis == 0 ? 0 : Math.max(0, effectiveTotal - totalExecuted.get()) * averageDurationMillis;
        return new FitbotDashboardSnapshot(
                sequence.incrementAndGet(),
                suiteName.get(),
                lastEvent.get().name(),
                status.get().name(),
                currentTest.get(),
                ConfigLoader.getInstance().getEnv().toUpperCase(),
                currentEndpoint.get(),
                effectiveTotal,
                passedCount.get(),
                failedCount.get(),
                skippedCount.get(),
                totalExecuted.get(),
                runningTests.size(),
                http2xxCount.get(),
                http4xxCount.get(),
                http5xxCount.get(),
                slaBreachCount.get(),
                startedAt,
                elapsedMillis,
                estimatedRemainingMillis,
                currentTestDurationMillis,
                averageDurationMillis,
                slowestTestName.get(),
                slowestTestDurationMillis.get(),
                slowestEndpointName.get(),
                slowestEndpointDurationMillis.get(),
                calculateHealthScore(averageDurationMillis),
                recentActivitiesSnapshot(),
                recentDurationsSnapshot(),
                failureHotspotsSnapshot(),
                endpointHotspotsSnapshot(),
                latestSlaWarning.get(),
                latestFailureMessage.get(),
                reportUrl.get(),
                bugReportUrl.get(),
                now
        );
    }

    private String shortFailure(Throwable cause) {
        if (cause == null) {
            return "";
        }
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            message = cause.getClass().getSimpleName();
        }
        if (Boolean.parseBoolean(resolveSetting("auto.rca.enabled", "false"))) {
            message = message + " | RCA: " + probableRca(message);
        }
        return trim(message);
    }

    private String probableRca(String message) {
        String lower = message == null ? "" : message.toLowerCase();
        if (lower.contains("status") || lower.contains("401") || lower.contains("403")) {
            return "Functional/auth contract mismatch or token policy change.";
        }
        if (lower.contains("p95") || lower.contains("p99") || lower.contains("latency") || lower.contains("sla")) {
            return "Performance degradation, blocking call, dependency latency, or virtual-thread configuration issue.";
        }
        if (lower.contains("trace") || lower.contains("metrics") || lower.contains("observability")) {
            return "Observability propagation or metrics exposure regression.";
        }
        if (lower.contains("jwt") || lower.contains("algorithm") || lower.contains("scope") || lower.contains("role")) {
            return "JWT validation hardening gap or claim validation regression.";
        }
        return "Review API evidence, assertion details, and service logs for the failing trace ID.";
    }

    private String trim(String value) {
        String flattened = value.replaceAll("\\s+", " ").trim();
        return flattened.length() > 180 ? flattened.substring(0, 177) + "..." : flattened;
    }

    private String safeText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private long completeDuration(String testId) {
        Long startedAtValue = runningTestStartedAt.remove(testId);
        long startedAt = startedAtValue == null ? 0L : startedAtValue;
        if (startedAt == 0L) {
            return 0L;
        }
        return Math.max(0, System.currentTimeMillis() - startedAt);
    }

    private void registerCompletedTest(String testName, String result, long durationMillis, String detail) {
        cumulativeDurationMillis.addAndGet(durationMillis);
        updateSlowestTest(testName, durationMillis);
        appendRecentActivity(new FitbotDashboardActivity(
                safeText(testName, "Unknown test"),
                result,
                durationMillis,
                System.currentTimeMillis(),
                trim(detail == null ? "" : detail)
        ));
        appendRecentDuration(durationMillis);
    }

    private void updateSlowestTest(String testName, long durationMillis) {
        if (durationMillis <= 0) {
            return;
        }
        long currentSlowest = slowestTestDurationMillis.get();
        while (durationMillis > currentSlowest && !slowestTestDurationMillis.compareAndSet(currentSlowest, durationMillis)) {
            currentSlowest = slowestTestDurationMillis.get();
        }
        if (durationMillis >= slowestTestDurationMillis.get()) {
            slowestTestName.set(safeText(testName, "Unknown test"));
        }
    }

    private void registerFailureGroup(String testName) {
        String group = safeText(testName, "Unknown").split("\\.")[0];
        failureCountsByGroup.merge(group, 1, Integer::sum);
    }

    private void updateSlowestEndpoint(String endpoint, long durationMillis) {
        if (durationMillis <= 0) {
            return;
        }
        long currentSlowest = slowestEndpointDurationMillis.get();
        while (durationMillis > currentSlowest && !slowestEndpointDurationMillis.compareAndSet(currentSlowest, durationMillis)) {
            currentSlowest = slowestEndpointDurationMillis.get();
        }
        if (durationMillis >= slowestEndpointDurationMillis.get()) {
            slowestEndpointName.set(endpoint);
        }
    }

    private void appendRecentActivity(FitbotDashboardActivity activity) {
        synchronized (recentActivities) {
            recentActivities.addFirst(activity);
            while (recentActivities.size() > 8) {
                recentActivities.removeLast();
            }
        }
    }

    private void appendRecentDuration(long durationMillis) {
        if (durationMillis <= 0) {
            return;
        }
        synchronized (recentDurations) {
            recentDurations.addLast(durationMillis);
            while (recentDurations.size() > 20) {
                recentDurations.removeFirst();
            }
        }
    }

    private List<FitbotDashboardActivity> recentActivitiesSnapshot() {
        synchronized (recentActivities) {
            return List.copyOf(recentActivities);
        }
    }

    private List<Long> recentDurationsSnapshot() {
        synchronized (recentDurations) {
            return List.copyOf(recentDurations);
        }
    }

    private List<String> failureHotspotsSnapshot() {
        return failureCountsByGroup.entrySet().stream()
                .sorted(Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue).reversed())
                .limit(3)
                .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
                .toList();
    }

    private List<String> endpointHotspotsSnapshot() {
        return endpointCounts.entrySet().stream()
                .sorted(Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue).reversed())
                .limit(3)
                .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
                .toList();
    }

    private long resolveCurrentTestDuration(long now) {
        if (runningTests.isEmpty()) {
            return 0L;
        }
        List<Long> durations = new ArrayList<>();
        for (Long startedAt : runningTestStartedAt.values()) {
            if (startedAt != null && startedAt > 0) {
                durations.add(Math.max(0, now - startedAt));
            }
        }
        return durations.stream().mapToLong(Long::longValue).max().orElse(0L);
    }

    private int calculateHealthScore(long averageDurationMillis) {
        int score = 100;
        score -= failedCount.get() * 22;
        score -= skippedCount.get() * 6;
        score -= slaBreachCount.get() * 8;
        if (averageDurationMillis > 3000) {
            score -= 10;
        } else if (averageDurationMillis > 1500) {
            score -= 5;
        }
        if (slowestTestDurationMillis.get() > 6000) {
            score -= 10;
        } else if (slowestTestDurationMillis.get() > 3000) {
            score -= 4;
        }
        return Math.max(0, Math.min(100, score));
    }

    private static String resolveSetting(String key, String defaultValue) {
        String systemValue = System.getProperty(key);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue.trim();
        }
        return ConfigLoader.getInstance().getProperty(key, defaultValue);
    }

    private void keepAliveIfConfigured() {
        int keepAliveSeconds;
        try {
            keepAliveSeconds = Integer.parseInt(resolveSetting("dashboard.keepalive.seconds", "0"));
        } catch (NumberFormatException e) {
            keepAliveSeconds = 0;
        }
        if (keepAliveSeconds <= 0 || server == null) {
            return;
        }
        final int keepAliveDurationSeconds = keepAliveSeconds;
        Thread keepAliveThread = new Thread(() -> {
            try {
                Thread.sleep(keepAliveDurationSeconds * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "fitbot-dashboard-keepalive");
        keepAliveThread.setDaemon(false);
        keepAliveThread.start();
    }

    private final class SseHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Headers headers = exchange.getResponseHeaders();
            headers.set("Content-Type", "text/event-stream; charset=UTF-8");
            headers.set("Cache-Control", "no-cache");
            headers.set("Connection", "keep-alive");
            headers.set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, 0);

            SseClient client = new SseClient(exchange);
            clients.add(client);
            client.send(OBJECT_MAPPER.writeValueAsString(snapshot()));
        }
    }

    private static final class SseClient {
        private final HttpExchange exchange;

        private SseClient(HttpExchange exchange) {
            this.exchange = exchange;
        }

        private boolean send(String json) {
            try {
                exchange.getResponseBody().write(("data: " + json + "\n\n").getBytes());
                exchange.getResponseBody().flush();
                return true;
            } catch (IOException e) {
                closeQuietly();
                return false;
            }
        }

        private void closeQuietly() {
            try {
                exchange.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static final class SettingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            java.util.Map<String, Object> settings = new java.util.LinkedHashMap<>();
            settings.put("voiceEnabled", Boolean.parseBoolean(resolveSetting("dashboard.voice.enabled", "false")));
            settings.put("voiceName", resolveSetting("dashboard.voice.name", "FitBot"));
            settings.put("greetingUser", resolveSetting("dashboard.greeting.user", ""));
            settings.put("preferredReport", resolveSetting("dashboard.report.preferred", "custom-html"));
            byte[] body = OBJECT_MAPPER.writeValueAsBytes(settings);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        }
    }

    private static final class StaticFileHandler implements HttpHandler {
        private final String resourceName;
        private final String contentType;

        private StaticFileHandler(String resourceName, String contentType) {
            this.resourceName = Objects.requireNonNull(resourceName);
            this.contentType = Objects.requireNonNull(contentType);
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] body = readResource(DASHBOARD_ROOT + resourceName);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        }

        private byte[] readResource(String path) throws IOException {
            try (var stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IOException("Dashboard resource not found: " + path);
                }
                return stream.readAllBytes();
            }
        }
    }

    private static final class FileSystemReportHandler implements HttpHandler {
        private final String path;
        private final String contentType;

        private FileSystemReportHandler(String path, String contentType) {
            this.path = path;
            this.contentType = contentType;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            java.nio.file.Path filePath = java.nio.file.Paths.get(path);
            if (!java.nio.file.Files.exists(filePath)) {
                byte[] body = ("Report not generated yet: " + path).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(404, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
                return;
            }
            byte[] body = java.nio.file.Files.readAllBytes(filePath);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        }
    }
}
