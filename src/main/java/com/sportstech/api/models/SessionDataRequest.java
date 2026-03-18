package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SessionDataRequest {
    private double calories;
    private int reps;
    private int powerConsumption;
    private int elapsedTime;
    private long time;
    private double weight;
    private int speed;
    private MuscleGroup muscleGroup;
    private boolean finish;
    private boolean syncEnabled;
    private int leftPullOutWeight;
    private int rightPullOutWeight;
    private int leftRetractWeight;
    private int rightRetractWeight;
    private int leftPullOutWeightRatio;
    private int rightPullOutWeightRatio;
    private int leftWeight;
    private int rightWeight;
    private String mode;
    private int level;
    private int workoutId;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MuscleGroup {
        private String value;
    }
}
