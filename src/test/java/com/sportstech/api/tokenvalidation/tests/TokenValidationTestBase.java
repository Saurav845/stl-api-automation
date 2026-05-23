package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.tokenvalidation.config.TokenValidationConfig;
import com.sportstech.api.tokenvalidation.report.TokenValidationReportExtension;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

@ExtendWith(TokenValidationReportExtension.class)
abstract class TokenValidationTestBase extends BaseApiTest {

    static {
        System.setProperty("test", System.getProperty("test", "Token Verification Migration Validation"));
    }

    protected final TokenValidationConfig tokenConfig = TokenValidationConfig.getInstance();

    @BeforeEach
    void attachTokenValidationEnvironment() {
        Allure.addAttachment("Token Validation Environment", "text/plain",
                tokenConfig.describeTarget(), ".txt");
    }

    protected void requireNewServiceConfigured() {
        assumeTrue(tokenConfig.runnableAgainstNewService(),
                "Token validation service is not configured. Provide real token.validation.* values and set token.validation.enabled=true.");
    }

    protected void requireContractParityConfigured() {
        assumeTrue(tokenConfig.runnableForContractParity(),
                "Contract parity is disabled or old/new token verification URLs are not configured.");
    }

    protected void requireObservabilityConfigured() {
        assumeTrue(tokenConfig.runnableForObservability(),
                "Observability checks are disabled or token validation service is not configured.");
    }
}
