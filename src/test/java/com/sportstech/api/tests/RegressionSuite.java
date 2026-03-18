package com.sportstech.api.tests;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        AuthTests.class,
        CreateCustomWorkoutTest.class,
        CustomWorkoutFlowTest.class,
        SgymProWorkoutTest.class,
        SmoveWorkoutBackwardCompatibilityTest.class,
        QuickStartWorkoutTest.class,
        SgymProWorkoutV1Test.class,
        SmoveTrainingTest.class,
        VideoWorkoutTest.class,
        CmsUserTests.class,
        SubscriptionExtensionTests.class,
})
public class RegressionSuite {
}
