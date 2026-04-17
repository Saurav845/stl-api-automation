package com.sportstech.api.tests;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        AuthTests.class,
        CreateCustomWorkoutTest.class,
        SgymProWorkoutTest.class,
//        SgymProWorkoutV1Test.class,
        SgymQuickstartWorkoutTest.class,
        CustomWorkoutFavouriteTest.class,
        CustomWorkoutListingTest.class,
        CustomWorkoutSearchTest.class,
//        CustomWorkoutFlowTest.class,
        CustomWorkoutSetValidationTest.class,
//        SmoveWorkoutBackwardCompatibilityTest.class,
//        QuickStartWorkoutTest.class,
//        SmoveTrainingTest.class,
//        VideoWorkoutTest.class,
//        CreateWorkoutTest.class,
//        GetAllActiveWorkoutsTest.class,
//        MuscleGroupEnumTest.class,
//        MovementPatternEnumTest.class,
//        TargetRegionEnumTest.class,
//        TrainingCategoryEnumTest.class,
//        SgymWorkoutFormatListingTest.class,

})
public class RegressionSuite {
}
