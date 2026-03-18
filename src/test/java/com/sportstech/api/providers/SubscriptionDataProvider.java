package com.sportstech.api.providers;

import org.junit.jupiter.params.provider.Arguments;
import java.util.stream.Stream;

public class SubscriptionDataProvider {

        public static Stream<Arguments> provideSubscriptionExtensionData() {
                return Stream.of(
                                // platform, userId, email, extensionDays, extensionTime, extensionReason,
                                // subscriptionOrderId, needReasonCategory (boolean)
                                Arguments.of("STRIPE", null, "newyear19@gmail.com", 30, 1799917796,
                                                "Free extension given due to customer request", null, false),
                                Arguments.of("BUNDLE", null, "hariom@gmail.com", 30, null,
                                                "Free extension given due to customer request", null, true),
                                Arguments.of("APP_STORE", null, "luffy@gmail.com", 90, null,
                                                "Free extension given due to customer request", null, true),
                                Arguments.of("PLAY_STORE", null, "testupgrade@gmail.com", 364, null,
                                                "Free extension given due to customer request",
                                                "GPA.3338-7099-5129-44153..3", false));
        }
}
