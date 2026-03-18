package com.sportstech.api.addon.healing.security;

import com.sportstech.api.addon.healing.config.HealingConfig;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Sanitizes request and response payloads before they are processed by an LLM.
 * Masks PII, tokens, and truncates large responses.
 */
public class PayloadSanitizer {

    // Common token patterns
    private static final Pattern JWT_PATTERN = Pattern.compile("eyJ[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\+?\\d{10,14}");

    /**
     * Sanitizes the payload by trimming it and masking sensitive information.
     */
    public static String sanitize(String payload) {
        if (payload == null) {
            return null;
        }

        int maxSize = HealingConfig.getInstance().getMaxPayloadSize();

        // Trim if too large to save LLM tokens and ensure fast execution
        String sanitized = payload;
        if (sanitized.length() > maxSize) {
            sanitized = sanitized.substring(0, maxSize) + "\n... [PAYLOAD TRUNCATED BY HEALING ADD-ON]";
        }

        // Mask JWT tokens
        Matcher jwtMatcher = JWT_PATTERN.matcher(sanitized);
        sanitized = jwtMatcher.replaceAll("[REDACTED_JWT]");

        // Mask Emails
        Matcher emailMatcher = EMAIL_PATTERN.matcher(sanitized);
        sanitized = emailMatcher.replaceAll("[REDACTED_EMAIL]");

        // Optional: Mask Phones (Could be aggressive, but safest for LLM)
        Matcher phoneMatcher = PHONE_PATTERN.matcher(sanitized);
        sanitized = phoneMatcher.replaceAll("[REDACTED_PHONE]");

        return sanitized;
    }
}
