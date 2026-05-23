package com.sportstech.api.tokenvalidation.assertion;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.response.Response;

import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class ContractAssertions {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Set<String> DYNAMIC_FIELD_NAMES = Set.of(
            "timestamp", "traceid", "trace_id", "spanid", "span_id", "requestid", "request_id",
            "duration", "durationms", "messageid", "message_id", "pathinstance");

    private ContractAssertions() {
    }

    public static void assertParity(Response oldResponse, Response newResponse,
                                    String traceHeaderName, String spanHeaderName) {
        assertEquals(oldResponse.statusCode(), newResponse.statusCode(), "Status code mismatch");
        assertContentTypeCompatible(oldResponse, newResponse);
        assertTraceHeaderBehavior(oldResponse, newResponse, traceHeaderName);
        assertSpanHeaderBehavior(oldResponse, newResponse, spanHeaderName);
        assertEquals(normalizedBody(oldResponse), normalizedBody(newResponse),
                "Normalized response body mismatch");
    }

    public static Object normalizedBody(Response response) {
        String body = response.body().asString();
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            Object json = MAPPER.readValue(body, new TypeReference<Object>() {
            });
            normalize(json);
            return json;
        } catch (Exception ignored) {
            return body.replaceAll("\\d{4}-\\d{2}-\\d{2}T[^\\s\"]+", "<timestamp>")
                    .replaceAll("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}", "<uuid>");
        }
    }

    @SuppressWarnings("unchecked")
    private static void normalize(Object node) {
        if (node instanceof Map<?, ?> map) {
            Iterator<? extends Map.Entry<?, ?>> iterator = map.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<?, ?> entry = iterator.next();
                String key = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
                if (DYNAMIC_FIELD_NAMES.contains(key)) {
                    iterator.remove();
                } else {
                    normalize(entry.getValue());
                }
            }
            return;
        }
        if (node instanceof List<?> list) {
            list.forEach(ContractAssertions::normalize);
        }
    }

    private static void assertContentTypeCompatible(Response oldResponse, Response newResponse) {
        String oldContentType = normalizeContentType(oldResponse.contentType());
        String newContentType = normalizeContentType(newResponse.contentType());
        assertEquals(oldContentType, newContentType, "Content-Type mismatch");
    }

    private static String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "";
        }
        return contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    private static void assertTraceHeaderBehavior(Response oldResponse, Response newResponse, String traceHeaderName) {
        boolean oldHasTrace = oldResponse.header(traceHeaderName) != null;
        boolean newHasTrace = newResponse.header(traceHeaderName) != null;
        assertEquals(oldHasTrace, newHasTrace, "Trace header presence mismatch");
    }

    private static void assertSpanHeaderBehavior(Response oldResponse, Response newResponse, String spanHeaderName) {
        boolean oldHasSpan = oldResponse.header(spanHeaderName) != null;
        boolean newHasSpan = newResponse.header(spanHeaderName) != null;
        assertEquals(oldHasSpan, newHasSpan, "Span header presence mismatch");
    }
}
