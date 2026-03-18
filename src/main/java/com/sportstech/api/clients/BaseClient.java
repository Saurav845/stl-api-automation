package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.utils.ApiPerformanceListener;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

public class BaseClient {

    protected RequestSpecification getRequestSpec(String baseUrl) {
        return getRequestSpec(baseUrl, ConfigLoader.getInstance().getProperty("stl.client"));
    }

    protected RequestSpecification getRequestSpec(String baseUrl, String stlClient) {
        String apiKey = ConfigLoader.getInstance().getProperty("api.key");

        return new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setContentType(ContentType.JSON)
                .addHeader("x-api-key", apiKey)
                .addHeader("x-stl-client", stlClient)
                .addFilter(new AllureRestAssured()) // Allure HTTP request/response logging
                .addFilter(new ApiPerformanceListener()) // Response-time attachment per API call
                .log(LogDetail.ALL)
                .build();
    }

}