package com.sportstech.api.tests;

import lombok.Data;

import java.util.List;

@Data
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

    public static CreateWorkoutRequestBuilder builder() {
        return new CreateWorkoutRequestBuilder();
    }

    @Data
    public static class Stage {
        private List<Translation> nameTranslations;
        private int duration;

        public static StageBuilder builder() {
            return new StageBuilder();
        }
    }

    @Data
    public static class Translation {
        private String language;
        private String text;

        public static TranslationBuilder builder() {
            return new TranslationBuilder();
        }
    }

    @Data
    public static class Image {
        private FileDetail file;
        private String type;

        public static ImageBuilder builder() {
            return new ImageBuilder();
        }
    }

    @Data
    public static class FileDetail {
        private String name;
        private String description;
        private String url;
        private Boolean secured;

        public static FileDetailBuilder builder() {
            return new FileDetailBuilder();
        }
    }

    @Data
    public static class Trainer {
        private String id;

        public static TrainerBuilder builder() {
            return new TrainerBuilder();
        }
    }

    @Data
    public static class ActivityType {
        private int id;

        public static ActivityTypeBuilder builder() {
            return new ActivityTypeBuilder();
        }
    }

    @Data
    public static class EquipmentSub {
        private int id;

        public static EquipmentSubBuilder builder() {
            return new EquipmentSubBuilder();
        }
    }

    public static class CreateWorkoutRequestBuilder {
        private final CreateWorkoutRequest request = new CreateWorkoutRequest();

        public CreateWorkoutRequestBuilder duration(int duration) {
            request.duration = duration;
            return this;
        }

        public CreateWorkoutRequestBuilder guided(boolean guided) {
            request.guided = guided;
            return this;
        }

        public CreateWorkoutRequestBuilder supportedLanguages(List<String> supportedLanguages) {
            request.supportedLanguages = supportedLanguages;
            return this;
        }

        public CreateWorkoutRequestBuilder videoUrl(String videoUrl) {
            request.videoUrl = videoUrl;
            return this;
        }

        public CreateWorkoutRequestBuilder equipmentType(String equipmentType) {
            request.equipmentType = equipmentType;
            return this;
        }

        public CreateWorkoutRequestBuilder difficulty(String difficulty) {
            request.difficulty = difficulty;
            return this;
        }

        public CreateWorkoutRequestBuilder type(String type) {
            request.type = type;
            return this;
        }

        public CreateWorkoutRequestBuilder applicableClients(List<String> applicableClients) {
            request.applicableClients = applicableClients;
            return this;
        }

        public CreateWorkoutRequestBuilder stagesList(List<Stage> stagesList) {
            request.stagesList = stagesList;
            return this;
        }

        public CreateWorkoutRequestBuilder imageList(List<Image> imageList) {
            request.imageList = imageList;
            return this;
        }

        public CreateWorkoutRequestBuilder contentAccessTypes(List<String> contentAccessTypes) {
            request.contentAccessTypes = contentAccessTypes;
            return this;
        }

        public CreateWorkoutRequestBuilder contentAccessLevel(int contentAccessLevel) {
            request.contentAccessLevel = contentAccessLevel;
            return this;
        }

        public CreateWorkoutRequestBuilder trainers(List<Trainer> trainers) {
            request.trainers = trainers;
            return this;
        }

        public CreateWorkoutRequestBuilder descTranslations(List<Translation> descTranslations) {
            request.descTranslations = descTranslations;
            return this;
        }

        public CreateWorkoutRequestBuilder titleTranslations(List<Translation> titleTranslations) {
            request.titleTranslations = titleTranslations;
            return this;
        }

        public CreateWorkoutRequestBuilder workoutActivityType(List<ActivityType> workoutActivityType) {
            request.workoutActivityType = workoutActivityType;
            return this;
        }

        public CreateWorkoutRequestBuilder equipmentSubcategory(List<EquipmentSub> equipmentSubcategory) {
            request.equipmentSubcategory = equipmentSubcategory;
            return this;
        }

        public CreateWorkoutRequest build() {
            return request;
        }
    }

    public static class StageBuilder {
        private final Stage stage = new Stage();

        public StageBuilder nameTranslations(List<Translation> nameTranslations) {
            stage.nameTranslations = nameTranslations;
            return this;
        }

        public StageBuilder duration(int duration) {
            stage.duration = duration;
            return this;
        }

        public Stage build() {
            return stage;
        }
    }

    public static class TranslationBuilder {
        private final Translation translation = new Translation();

        public TranslationBuilder language(String language) {
            translation.language = language;
            return this;
        }

        public TranslationBuilder text(String text) {
            translation.text = text;
            return this;
        }

        public Translation build() {
            return translation;
        }
    }

    public static class ImageBuilder {
        private final Image image = new Image();

        public ImageBuilder file(FileDetail file) {
            image.file = file;
            return this;
        }

        public ImageBuilder type(String type) {
            image.type = type;
            return this;
        }

        public Image build() {
            return image;
        }
    }

    public static class FileDetailBuilder {
        private final FileDetail fileDetail = new FileDetail();

        public FileDetailBuilder name(String name) {
            fileDetail.name = name;
            return this;
        }

        public FileDetailBuilder description(String description) {
            fileDetail.description = description;
            return this;
        }

        public FileDetailBuilder url(String url) {
            fileDetail.url = url;
            return this;
        }

        public FileDetailBuilder secured(Boolean secured) {
            fileDetail.secured = secured;
            return this;
        }

        public FileDetail build() {
            return fileDetail;
        }
    }

    public static class TrainerBuilder {
        private final Trainer trainer = new Trainer();

        public TrainerBuilder id(String id) {
            trainer.id = id;
            return this;
        }

        public Trainer build() {
            return trainer;
        }
    }

    public static class ActivityTypeBuilder {
        private final ActivityType activityType = new ActivityType();

        public ActivityTypeBuilder id(int id) {
            activityType.id = id;
            return this;
        }

        public ActivityType build() {
            return activityType;
        }
    }

    public static class EquipmentSubBuilder {
        private final EquipmentSub equipmentSub = new EquipmentSub();

        public EquipmentSubBuilder id(int id) {
            equipmentSub.id = id;
            return this;
        }

        public EquipmentSub build() {
            return equipmentSub;
        }
    }
}
