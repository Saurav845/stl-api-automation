package com.sportstech.api.tests;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
                SmoveTrainingTest.class,
                QuickStartWorkoutTest.class,
                ProdUserTrendTest.class
})
public class TrendSuite {
}
