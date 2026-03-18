package com.sportstech.api.tests;

import com.sportstech.api.clients.AppBuildMgmtClient;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Epic("App Build Management")
@Feature("Build Info")
public class AppBuildInfoTest {

    private final AppBuildMgmtClient appBuildMgmtClient = new AppBuildMgmtClient();

    @ParameterizedTest
    @ValueSource(strings = { "STL_FLAGSHIP", "SGYM_PRO" })
    @Story("User can retrieve build information for specific app types")
    @Description("Verifies the GET /api/buildinfo/{type} endpoint returns a 200 OK for given types.")
    @Severity(SeverityLevel.NORMAL)
    @Tag("app_build_info")
    public void testGetBuildInfo(String type) {
        Response response = appBuildMgmtClient.getBuildInfo(type);

        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: getBuildInfo for " + type + " | Time: " + time + "ms | Status: " + statusCode);

        assertEquals(200, statusCode, "Expected status code 200 OK for type " + type + ", but got " + statusCode
                + ". Response: " + response.getBody().asString());
    }
}
