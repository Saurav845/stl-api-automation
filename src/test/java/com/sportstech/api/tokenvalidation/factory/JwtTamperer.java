package com.sportstech.api.tokenvalidation.factory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class JwtTamperer {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private JwtTamperer() {
    }

    public static String tamperPayloadClaim(String token, String claim, Object value) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return malformedToken();
            }
            Map<String, Object> payload = MAPPER.readValue(
                    URL_DECODER.decode(parts[1]), new TypeReference<>() {
                    });
            payload.put(claim, value);
            parts[1] = URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(payload));
            return String.join(".", parts);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to tamper JWT payload", e);
        }
    }

    public static String removePayloadClaim(String token, String claim) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return malformedToken();
            }
            Map<String, Object> payload = MAPPER.readValue(
                    URL_DECODER.decode(parts[1]), new TypeReference<>() {
                    });
            payload.remove(claim);
            parts[1] = URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(payload));
            return String.join(".", parts);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to remove JWT payload claim", e);
        }
    }

    public static String invalidSignature(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return token + "invalid";
        }
        String signature = parts[2];
        parts[2] = signature.isEmpty()
                ? "invalid-signature"
                : signature.substring(0, signature.length() - 1) + flipLastChar(signature);
        return String.join(".", parts);
    }

    public static String malformedToken() {
        return "not-a-jwt-token";
    }

    public static String largePayloadToken(String token) {
        Map<String, Object> largeClaim = new LinkedHashMap<>();
        largeClaim.put("padding", "A".repeat(32_000));
        return tamperPayloadClaim(token, "largePayload", largeClaim);
    }

    private static String flipLastChar(String signature) {
        char last = signature.charAt(signature.length() - 1);
        return String.valueOf(last == 'a' ? 'b' : 'a');
    }

    public static String headerInjectionValue(String token) {
        return "Bearer " + token + "\r\nX-Injected-Header: true";
    }

    public static String specialCharacterAuthorizationValue() {
        return "Bearer \"'<>%0d%0a${jndi:ldap://invalid.local/a}";
    }

    public static String base64UrlJson(Map<String, Object> value) {
        try {
            return URL_ENCODER.encodeToString(MAPPER.writeValueAsString(value).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to encode JWT JSON segment", e);
        }
    }
}
