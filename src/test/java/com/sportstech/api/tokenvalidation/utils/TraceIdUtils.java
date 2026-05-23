package com.sportstech.api.tokenvalidation.utils;

import java.util.UUID;

public final class TraceIdUtils {

    private TraceIdUtils() {
    }

    public static String newTraceId() {
        return "token-validation-" + UUID.randomUUID();
    }
}
