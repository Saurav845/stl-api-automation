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
public class MuscleGroupRequest {
    private Integer id;
    private String value;
    private Integer index;
    private String displayName;
    private String description;
    private Boolean active;
    private List<Translation> displayNameTranslations;
    private List<Translation> descriptionTranslations;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Translation {
        private String language;
        private String text;
    }
}
