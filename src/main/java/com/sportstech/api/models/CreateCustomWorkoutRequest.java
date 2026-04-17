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
public class CreateCustomWorkoutRequest {
    private String name;
    private String iconValue;
    private String status;
    private int totalWorkouts;
    
    @com.fasterxml.jackson.annotation.JsonProperty("isFavourite")
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Boolean isFavourite;
    private List<CustomWorkoutMapping> customWorkoutMappings;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CustomWorkoutMapping {
        private WorkoutIdentifier workout;
        private List<WorkoutSet> workoutSets;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class WorkoutIdentifier {
        private int id;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class WorkoutSet {
        private int setOrder;
        private String type;
        private double value;
        private double weight;
        private int restTime;
        private String mode;
        private Integer level;
    }
}
