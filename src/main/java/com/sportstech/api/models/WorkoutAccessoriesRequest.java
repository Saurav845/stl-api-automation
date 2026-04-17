package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkoutAccessoriesRequest {

    private Integer id;
    private String value;
    private List<Translation> nameTranslations;
    private List<ImageEntry> imageList;
    private Map<String, ImageEntry> images;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Translation {
        private String language;
        private String text;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ImageEntry {
        private Integer id;
        private String type;
        private FileDetail file;

        @Data
        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        public static class FileDetail {
            private Integer id;
            private String name;
            private String description;
            private String url;
            private Boolean secured;
        }
    }
}
