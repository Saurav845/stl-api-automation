package com.sportstech.api.tokenvalidation.utils;

import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import io.restassured.response.Response;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrentTokenVerificationRunner {

    private final TokenVerificationClient client;

    public ConcurrentTokenVerificationRunner(TokenVerificationClient client) {
        this.client = client;
    }

    public Result runValidTokenLoad(String token, int concurrency) {
        ExecutorService executor = executorFor(concurrency);
        List<Long> latencies = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger serverErrors = new AtomicInteger();
        AtomicInteger failedResponses = new AtomicInteger();
        AtomicInteger exceptions = new AtomicInteger();

        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < concurrency; i++) {
                tasks.add(() -> {
                    long start = System.nanoTime();
                    try {
                        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());
                        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                        latencies.add(elapsedMs);
                        if (response.statusCode() >= 500) {
                            serverErrors.incrementAndGet();
                        }
                        if (response.statusCode() < 200 || response.statusCode() >= 300) {
                            failedResponses.incrementAndGet();
                        }
                    } catch (Throwable t) {
                        exceptions.incrementAndGet();
                    }
                    return null;
                });
            }

            List<Future<Void>> futures = executor.invokeAll(tasks);
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Concurrent token verification load failed", e);
        } finally {
            executor.shutdown();
        }

        return new Result(concurrency, latencies, serverErrors.get(), failedResponses.get(), exceptions.get());
    }

    private ExecutorService executorFor(int concurrency) {
        try {
            Method method = Executors.class.getMethod("newVirtualThreadPerTaskExecutor");
            return (ExecutorService) method.invoke(null);
        } catch (ReflectiveOperationException ignored) {
            return Executors.newFixedThreadPool(Math.min(concurrency, 64));
        }
    }

    public record Result(int requestedRequests, List<Long> latencies, int serverErrors,
                         int failedResponses, int exceptions) {

        public int completedRequests() {
            return latencies.size();
        }

        public long averageMs() {
            return PercentileUtils.average(latencies);
        }

        public long p95Ms() {
            return PercentileUtils.percentile(latencies, 95);
        }

        public long p99Ms() {
            return PercentileUtils.percentile(latencies, 99);
        }

        public long maxMs() {
            return PercentileUtils.max(latencies);
        }

        public double errorRate() {
            if (requestedRequests == 0) {
                return 0;
            }
            return (failedResponses + exceptions) / (double) requestedRequests;
        }

        public String summary() {
            return "requested=" + requestedRequests
                    + ", completed=" + completedRequests()
                    + ", avgMs=" + averageMs()
                    + ", p95Ms=" + p95Ms()
                    + ", p99Ms=" + p99Ms()
                    + ", maxMs=" + maxMs()
                    + ", serverErrors=" + serverErrors
                    + ", failedResponses=" + failedResponses
                    + ", exceptions=" + exceptions
                    + ", errorRate=" + errorRate();
        }
    }
}
