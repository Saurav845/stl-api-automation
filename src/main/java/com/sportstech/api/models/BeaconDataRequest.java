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
public class BeaconDataRequest {
    private String activity;
    private List<HistoryData> historyData;
    private String hrmDevice;
    private boolean hrmConnected;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class HistoryData {
        private double rpm;
        private double distance;
        private double powerConsumption;
        private double frequency;
        private int oscillation;
        private double incline;
        private double pace;
        private double resistance;
        private int vibration;
        private int elapsedTime;
        private int totalStrokes;
        private double spm;
        private double speed;
        private double calories;
        private int steps;
        private double bpm;
    }
}
