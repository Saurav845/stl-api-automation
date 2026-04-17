package com.sportstech.api.models;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Beacon payload for SGYM PRO session data.
 *
 * Business rule: {@code powerConsumption} must only be present in the JSON when
 * {@code reps} is a valid non-zero value. The {@code @JsonInclude(NON_NULL)}
 * annotation enforces this at the serialization layer — any field left unset
 * in the builder (null) is silently omitted from the outgoing JSON, preventing
 * the server from receiving and persisting {@code "powerConsumption": null}
 * on zero-rep or finish packets.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SessionDataRequest {
    private Double calories;
    private Integer reps;
    private Double powerConsumption;
    private Integer elapsedTime;
    private Long time;
    private Double weight;
    private Double speed;
    private MuscleGroup muscleGroup;
    private Boolean finish;
    private Boolean syncEnabled;
    private Double leftPullOutWeight;
    private Double rightPullOutWeight;
    private Double leftRetractWeight;
    private Double rightRetractWeight;
    private Double leftPullOutWeightRatio;
    private Double rightPullOutWeightRatio;
    private Double leftWeight;
    private Double rightWeight;
    private String mode;
    private Integer level;
    private Integer workoutId;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MuscleGroup {
        private String value;
    }
}
