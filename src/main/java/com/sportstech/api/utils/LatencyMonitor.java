package com.sportstech.api.utils;

import java.util.Collections;
import java.util.List;

public class LatencyMonitor {
    public static long calculateP95(List<Long> latencies) {
        Collections.sort(latencies);
        int index = (int) Math.ceil(0.95 * latencies.size()) - 1;
        return latencies.get(index);
    }
}