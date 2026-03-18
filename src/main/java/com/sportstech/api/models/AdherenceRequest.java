package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdherenceRequest {
    private Integer workoutId;
    private String workoutHistoryId;
    private Integer moveConfigId;
    private boolean completed;
    private Integer workoutFeedbackScore;
    private Integer totalElapsedTime;
    private Double speed;
    private Double incline;
}
