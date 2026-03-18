package com.sportstech.api.tests;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CreateWorkoutRequest {
    private int duration;
    private boolean guided;
    private List<String> supportedLanguages;
    private String videoUrl;
    private String equipmentType;
    private String difficulty;
    private String type;
    private List<String> applicableClients;
    private List<Stage> stagesList;
    private List<Image> imageList;
    private List<String> contentAccessTypes;
    private int contentAccessLevel;
    private List<Trainer> trainers;
    private List<Translation> descTranslations;
    private List<Translation> titleTranslations;
    private List<ActivityType> workoutActivityType;
    private List<EquipmentSub> equipmentSubcategory;

    @Data
    @Builder
    public static class Stage {
        private List<Translation> nameTranslations;
        private int duration;
    }

    @Data
    @Builder
    public static class Translation {
        private String language;
        private String text;
    }

    @Data
    @Builder
    public static class Image {
        private FileDetail file;
        private String type;
    }

    @Data
    @Builder
    public static class FileDetail {
        private String name;
        private String description;
        private String url;
        private Boolean secured;
    }

    @Data
    @Builder
    public static class Trainer {
        private String id;
    }

    @Data
    @Builder
    public static class ActivityType {
        private int id;
    }

    @Data
    @Builder
    public static class EquipmentSub {
        private int id;
    }
}
