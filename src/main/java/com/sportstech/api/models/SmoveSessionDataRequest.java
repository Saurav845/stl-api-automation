package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SmoveSessionDataRequest {
    private List<MoveHistoryData> moveHistoryData;
    private boolean hrmConnected;
    private String activity;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MoveHistoryData {
        private double distance;
        private double powerConsumption;
        private double calories;
        private int incline;
        private boolean finish;
        private double speed;
        private int elapsedTime;
        private double bpm;
        private int steps;
        private long time;
    }
}
