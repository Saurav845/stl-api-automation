package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StartWorkoutRequest {
    private CustomWorkout customWorkout;
    private Workout workout;
    private String connectedEquipmentModel;
    private EquipmentSubcategory equipmentSubcategory;

    private Integer userTrainingProgrammeDataId;
    private MoveWorkoutConfig moveWorkoutConfig;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CustomWorkout {
        private int id;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Workout {
        private int id;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EquipmentSubcategory {
        private int id;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MoveWorkoutConfig {
        private int id;
    }
}
