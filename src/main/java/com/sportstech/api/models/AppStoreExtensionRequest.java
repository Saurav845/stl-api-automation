package com.sportstech.api.models;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AppStoreExtensionRequest {
    private String email;
    private Integer extensionDays;
    private String freeExtensionReason;
    private SubscriptionExtensionRequest.FreeExtensionReasonCategory freeExtensionReasonCategory;
}
