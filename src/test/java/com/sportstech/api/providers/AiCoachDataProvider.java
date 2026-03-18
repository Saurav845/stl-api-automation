package com.sportstech.api.providers;

import org.junit.jupiter.params.provider.Arguments;
import java.util.Arrays;
import java.util.stream.Stream;

public class AiCoachDataProvider {

    public static Stream<Arguments> provideAiCoachData() {
        return Stream.of(
                Arguments.of(4862, 10, Arrays.asList(28, 30), "THUMBS_DOWN", "I am Iron man of sportstech", "TONE", "it is corrected now")
        );
    }
}
