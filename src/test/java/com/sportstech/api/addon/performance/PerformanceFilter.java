package com.sportstech.api.addon.performance;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

public class PerformanceFilter implements Filter {

    private static final long MAX_RESPONSE_TIME_MS = 300L;

    @Override
    public Response filter(FilterableRequestSpecification requestSpec, FilterableResponseSpecification responseSpec, FilterContext ctx) {
        long startTime = System.currentTimeMillis();

        // Measure Latency (time until ctx.next returns headers)
        Response response = ctx.next(requestSpec, responseSpec);
        long latency = System.currentTimeMillis() - startTime;

        // Measure Total Response Time (time until the full response body is processed)
        response.getBody().asByteArray(); // Force full body read
        long totalResponseTime = System.currentTimeMillis() - startTime;

        String method = requestSpec.getMethod();
        String uri = requestSpec.getURI();

        // Allure Integration
        String metricsContent = String.format("Endpoint: %s %s\nNetwork Latency: %d ms\nTotal Response Time: %d ms",
                method, uri, latency, totalResponseTime);
        Allure.addAttachment("Performance Metrics", metricsContent);

        // Assertion
        if (totalResponseTime > MAX_RESPONSE_TIME_MS) {
            throw new AssertionError(String.format("API Response time exceeded threshold. Endpoint: %s %s took %d ms",
                    method, uri, totalResponseTime));
        }

        return response;
    }
}
