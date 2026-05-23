package com.sportstech.api.tokenvalidation.utils;

import java.util.regex.Pattern;

public final class TokenLogSanitizer {

    private static final Pattern JWT_PATTERN = Pattern.compile(
            "eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*");

    private TokenLogSanitizer() {
    }

    public static String redact(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return JWT_PATTERN.matcher(value)
                .replaceAll("eyJ***.***.***")
                .replaceAll("(?i)Authorization\\s*[:=]\\s*Bearer\\s+\\S+", "Authorization: Bearer ***redacted***");
    }
}
