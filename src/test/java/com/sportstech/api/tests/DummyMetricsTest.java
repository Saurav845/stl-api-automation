package com.sportstech.api.tests;

import com.sportstech.api.addon.metrics.PrometheusExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.fail;

@ExtendWith(PrometheusExtension.class)
public class DummyMetricsTest {

    @Test
    public void testFailureOne() {
        fail("1 expectation failed.\nExpected status code <200> but was <500>.");
    }

    @Test
    public void testFailureTwo() {
        fail("Create Custom Workout failed — {\"message\":\"could not execute statement [ERROR: column \\\"favourite_at\\\" of relation \\\"custom_workout\\\" does not exist [insert into custom_workout...\",\"status\":500,\"errors\":[]}");
    }
}
