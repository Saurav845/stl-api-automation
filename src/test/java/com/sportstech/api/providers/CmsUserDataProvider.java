package com.sportstech.api.providers;

import org.junit.jupiter.params.provider.Arguments;
import java.util.stream.Stream;

public class CmsUserDataProvider {

    /**
     * Provides User ID, Email, and optionally a DOB to update.
     */
    public static Stream<Arguments> provideCmsUserData() {
        return Stream.of(
                Arguments.of("4720", "kalu@gmail.com", "2000-10-27")
        // Add more users here if needed
        );
    }

    /**
     * Provides dynamically only the User ID for Onboarding and CMS specific
     * endpoints
     */
    public static Stream<Arguments> provideUserId() {
        return Stream.of(
                Arguments.of("4720"));
    }
}
