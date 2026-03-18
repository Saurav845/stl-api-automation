package com.sportstech.api.models;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class SubmitFeedbackRequest {
    private Integer userId;
    private Integer sessionId;
    private List<Integer> messageIds;
    private String reaction;
    private String correctedResponse;
    private String category;
    private String comments;
}
