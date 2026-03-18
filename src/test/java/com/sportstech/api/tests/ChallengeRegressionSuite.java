package com.sportstech.api.tests;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        GetActiveChallengesTest.class,
        SmoveTrainingTest.class,
        SmoveTrainingRepeatTest.class,
        ChallengeGoalsValidationTest.class,
})
public class ChallengeRegressionSuite {
}
