package com.sportstech.api.addon.performance;

import io.restassured.RestAssured;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public class GlobalPerformanceExtension implements BeforeAllCallback {

    private static volatile boolean registered = false;

    @Override
    public void beforeAll(ExtensionContext context) {
        if (!registered) {
            synchronized (GlobalPerformanceExtension.class) {
                if (!registered) {
                    RestAssured.filters(new PerformanceFilter());
                    registered = true;
                }
            }
        }
    }
}
