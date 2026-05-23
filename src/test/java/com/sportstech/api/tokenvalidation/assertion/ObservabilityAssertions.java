package com.sportstech.api.tokenvalidation.assertion;

import com.sportstech.api.tokenvalidation.utils.TokenLogSanitizer;
import io.restassured.response.Response;

import static org.junit.jupiter.api.Assertions.*;

public final class ObservabilityAssertions {

    private ObservabilityAssertions() {
    }

    public static void assertTraceGenerated(Response response, String traceHeaderName) {
        assertNotNull(response.header(traceHeaderName),
                "Service should generate " + traceHeaderName + " when it is absent");
        assertFalse(response.header(traceHeaderName).isBlank(),
                traceHeaderName + " should not be blank");
    }

    public static void assertTracePreserved(Response response, String traceHeaderName, String expectedTraceId) {
        assertEquals(expectedTraceId, response.header(traceHeaderName),
                "Service should preserve supplied " + traceHeaderName);
    }

    public static void assertSpanBehaviorIfPresent(Response response, String spanHeaderName) {
        String spanId = response.header(spanHeaderName);
        if (spanId != null) {
            assertFalse(spanId.isBlank(), spanHeaderName + " should not be blank when emitted");
        }
    }

    public static void assertNoTokenLeakage(Response response, String token) {
        String body = response.body().asString();
        if (token != null && !token.isBlank()) {
            assertFalse(body.contains(token), "Response must not expose the full JWT");
        }
        assertEquals(TokenLogSanitizer.redact(body), body,
                "Response contains JWT-like sensitive material");
    }

    public static void assertMetricsContainTokenOrHttpServerCounters(Response response) {
        String body = response.body().asString();
        assertTrue(body.contains("token") || body.contains("http_server_requests") || body.contains("http.server.requests"),
                "Metrics endpoint should expose token verification or HTTP server request metrics");
    }
}
