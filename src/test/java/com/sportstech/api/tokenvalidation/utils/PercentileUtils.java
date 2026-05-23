package com.sportstech.api.tokenvalidation.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PercentileUtils {

    private PercentileUtils() {
    }

    public static long average(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return Math.round(values.stream().mapToLong(Long::longValue).average().orElse(0));
    }

    public static long percentile(List<Long> values, double percentile) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }

    public static long max(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return Collections.max(values);
    }
}
