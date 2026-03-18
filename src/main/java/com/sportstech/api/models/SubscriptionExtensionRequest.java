package com.sportstech.api.models;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SubscriptionExtensionRequest {
    private String platform;
    private Long userId; // Can be null
    private String email; // Can be null
    private Integer extensionDays; // Can be null
    private Long extensionTime; // Can be null
    private String extensionReason;
    private String subscriptionOrderId; // Can be null
    private FreeExtensionReasonCategory freeExtensionReasonCategory; // Can be null

    @Data
    @Builder
    public static class FreeExtensionReasonCategory {
        private Integer id;
    }
}
