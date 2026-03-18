package com.sportstech.api.addon.healing.aspect;

import com.sportstech.api.addon.healing.analyzer.FailureClassifier;
import com.sportstech.api.addon.healing.config.HealingConfig;
import com.sportstech.api.addon.healing.engine.*;
import com.sportstech.api.addon.healing.enums.FailureClassification;
import com.sportstech.api.addon.healing.report.AllureHealingReporter;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

@Aspect
public class RestAssuredHealingAspect {

    private final HealingConfig config = HealingConfig.getInstance();
    private final FailureClassifier classifier = new FailureClassifier();
    private final HealingEngine engine = new HealingEngine(new DummyLlmAdvisor()); // Plug your real LLM Advisor here

    /**
     * Intercepts RestAssured body path extractions or body assertions.
     * We intercept ValidatableResponseOptionsImpl.body(path, matcher, ...)
     */
    @Around("call(* io.restassured.response.ValidatableResponseOptions+.body(String, ..)) && args(path, ..)")
    public Object healBodyAssertion(ProceedingJoinPoint joinPoint, String path) throws Throwable {
        if (!config.isHealingEnabled()) {
            return joinPoint.proceed(); // No overhead when disabled
        }

        try {
            // Attempt normal execution
            return joinPoint.proceed();
        } catch (Throwable t) {
            // Intercept failure
            Object target = joinPoint.getTarget();
            if (target instanceof ValidatableResponse) {
                Response originalResponse = ((ValidatableResponse) target).extract().response();

                FailureClassification classification = classifier.classify(originalResponse, t, path);

                if (classification == FailureClassification.CONTRACT_DRIFT
                        || classification == FailureClassification.TEST_BUG) {

                    HealingContext context = HealingContext.builder()
                            .originalJsonPath(path)
                            .responseBody(originalResponse.getBody().asString())
                            .statusCode(originalResponse.getStatusCode())
                            .errorMessage(t.getMessage())
                            .failingClassName(joinPoint.getSignature().getDeclaringTypeName())
                            .build();

                    HealingSuggestion suggestion = engine.dispatch(context);

                    if (suggestion != null && suggestion.getSuggestedJsonPath() != null) {
                        try {
                            // Rebuild arguments with the new path
                            Object[] currentArgs = joinPoint.getArgs();
                            currentArgs[0] = suggestion.getSuggestedJsonPath();

                            // Retry the execution with the healed path
                            Object result = joinPoint.proceed(currentArgs);

                            // Log to Allure if retry succeeds
                            AllureHealingReporter.reportHealing(context, suggestion, true);
                            return result; // Successfully healed! Proceed without failing the test.

                        } catch (Throwable retryFailure) {
                            // Retry failed, report the suggestion but fail anyway
                            AllureHealingReporter.reportHealing(context, suggestion, false);
                            throw t; // Rethrow original on failure
                        }
                    }
                }
            }
            throw t; // Rethrow if not eligible or healing failed to find a path
        }
    }
}
