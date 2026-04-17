package com.sportstech.api.tests.support;

import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public final class SgymSummaryAssertions {

    private SgymSummaryAssertions() {
    }

    public static void assertPowerPercentagePresentAndValid(Response response) {
        assertEquals(200, response.statusCode(), "SGym summary API should return 200: " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"), "SGym summary response body status should be 200");

        Map<String, Object> data = response.jsonPath().getMap("data");
        assertNotNull(data, "SGym summary response data should not be null");

        Double averagePower = findFirstNumberByKey(data, List.of("averagePower", "avgPower", "powerAverage"));
        assertNotNull(averagePower, "Average power field should be present somewhere in the SGym summary response");
        assertNotEquals(0.0d, averagePower, "Average power should not be zero for percentage validation");

        List<Map<String, Object>> graphPoints = new ArrayList<>();
        collectMapsContainingKeys(data, graphPoints, "percentage");
        assertFalse(graphPoints.isEmpty(), "Summary should contain at least one graph point with percentage");

        int validatedPoints = 0;
        for (Map<String, Object> point : graphPoints) {
            Double repPower = firstNumber(point, "power", "repPower", "powerConsumption", "avgRepPower");
            Number percentage = firstNumberObject(point, "percentage");

            if (repPower == null || percentage == null) {
                continue;
            }

            long expectedPercentage = Math.round(((repPower - averagePower) / averagePower) * 100);
            assertEquals(expectedPercentage, percentage.longValue(),
                    "Percentage should match rounded power-difference formula for point: " + point);
            validatedPoints++;
        }

        assertTrue(validatedPoints > 0,
                "At least one graph point should contain both rep power and percentage for formula validation");
    }

    private static Double findFirstNumberByKey(Object node, List<String> keys) {
        if (node instanceof Map<?, ?> map) {
            for (String key : keys) {
                Object value = map.get(key);
                if (value instanceof Number number) {
                    return number.doubleValue();
                }
            }
            for (Object value : map.values()) {
                Double found = findFirstNumberByKey(value, keys);
                if (found != null) {
                    return found;
                }
            }
        } else if (node instanceof List<?> list) {
            for (Object value : list) {
                Double found = findFirstNumberByKey(value, keys);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void collectMapsContainingKeys(Object node, List<Map<String, Object>> matches, String... keys) {
        if (node instanceof Map<?, ?> rawMap) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) rawMap;

            boolean containsAll = true;
            for (String key : keys) {
                if (!map.containsKey(key)) {
                    containsAll = false;
                    break;
                }
            }
            if (containsAll) {
                matches.add(map);
            }
            for (Object value : map.values()) {
                collectMapsContainingKeys(value, matches, keys);
            }
        } else if (node instanceof List<?> list) {
            for (Object value : list) {
                collectMapsContainingKeys(value, matches, keys);
            }
        }
    }

    private static Double firstNumber(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object value = map.get(key);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
        }
        return null;
    }

    private static Number firstNumberObject(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object value = map.get(key);
            if (value instanceof Number number) {
                return number;
            }
        }
        return null;
    }
}
