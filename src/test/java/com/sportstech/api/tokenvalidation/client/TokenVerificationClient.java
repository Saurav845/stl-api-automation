package com.sportstech.api.tokenvalidation.client;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.tokenvalidation.config.TokenValidationConfig;
import com.sportstech.api.tokenvalidation.report.TokenValidationApiEvidence;
import com.sportstech.api.tokenvalidation.report.TokenValidationExecutionContext;
import com.sportstech.api.tokenvalidation.utils.TokenLogSanitizer;
import com.sportstech.api.utils.ApiPerformanceListener;
import io.qameta.allure.Allure;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import io.restassured.specification.RequestSpecification;

import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class TokenVerificationClient {

    private final TokenValidationConfig tokenConfig = TokenValidationConfig.getInstance();
    private final ConfigLoader config = ConfigLoader.getInstance();
    private final String baseUrl;

    public TokenVerificationClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public static TokenVerificationClient newWebMvc() {
        return new TokenVerificationClient(TokenValidationConfig.getInstance().newWebMvcBaseUrl());
    }

    public static TokenVerificationClient oldWebFlux() {
        return new TokenVerificationClient(TokenValidationConfig.getInstance().oldWebFluxBaseUrl());
    }

    public Response verifyBearerToken(String token, String traceId) {
        return verifyWithAuthorization("Bearer " + token, traceId);
    }

    public Response verifyWithAuthorization(String authorizationHeaderValue, String traceId) {
        RequestSpecification request = given()
                .spec(requestSpec())
                .header("Authorization", authorizationHeaderValue);
        if (traceId != null && !traceId.isBlank()) {
            request.header(tokenConfig.traceHeaderName(), traceId);
        }
        return request.when().post(tokenConfig.endpointPath());
    }

    public Response verifyWithoutAuthorization(String traceId) {
        RequestSpecification request = given().spec(requestSpec());
        if (traceId != null && !traceId.isBlank()) {
            request.header(tokenConfig.traceHeaderName(), traceId);
        }
        return request.when().post(tokenConfig.endpointPath());
    }

    public Response health() {
        return given().spec(requestSpec()).when().get(tokenConfig.healthPath());
    }

    public Response info() {
        return given().spec(requestSpec()).when().get(tokenConfig.infoPath());
    }

    public Response threadInfo() {
        return given().spec(requestSpec()).when().get(tokenConfig.threadInfoPath());
    }

    public Response metrics() {
        return given().spec(requestSpec()).when().get(tokenConfig.metricsPath());
    }

    private RequestSpecification requestSpec() {
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setAccept(ContentType.JSON)
                .setContentType(ContentType.JSON)
                .setConfig(RestAssuredConfig.config()
                        .httpClient(HttpClientConfig.httpClientConfig()
                                .setParam("http.connection.timeout", (int) tokenConfig.connectTimeout().toMillis())
                                .setParam("http.socket.timeout", (int) tokenConfig.timeout().toMillis())))
                .addFilter(new ApiPerformanceListener())
                .addFilter(sanitizedAllureFilter());

        if (tokenConfig.includeApiKey()) {
            String apiKey = config.getProperty("api.key", "");
            if (!apiKey.isBlank()) {
                builder.addHeader("x-api-key", apiKey);
            }
            String stlClient = config.getProperty("stl.client", "");
            if (!stlClient.isBlank()) {
                builder.addHeader("x-stl-client", stlClient);
            }
        }

        return builder.build();
    }

    private Filter sanitizedAllureFilter() {
        return (FilterableRequestSpecification requestSpec,
                FilterableResponseSpecification responseSpec,
                FilterContext ctx) -> {
            long start = System.currentTimeMillis();
            Response response = ctx.next(requestSpec, responseSpec);
            long durationMs = System.currentTimeMillis() - start;

            Map<String, String> safeHeaders = new LinkedHashMap<>();
            requestSpec.getHeaders().forEach(header -> {
                String name = header.getName();
                if ("authorization".equalsIgnoreCase(name) || "x-api-key".equalsIgnoreCase(name)) {
                    safeHeaders.put(name, "***redacted***");
                } else {
                    safeHeaders.put(name, header.getValue());
                }
            });

            String body = TokenLogSanitizer.redact(response.getBody().asString());
            if (body != null && body.length() > 3000) {
                body = body.substring(0, 3000) + "...[truncated]";
            }

            Map<String, String> safeResponseHeaders = new LinkedHashMap<>();
            response.getHeaders().forEach(header -> safeResponseHeaders.put(header.getName(),
                    TokenLogSanitizer.redact(header.getValue())));
            String traceId = response.header(tokenConfig.traceHeaderName());
            if ((traceId == null || traceId.isBlank()) && requestSpec.getHeaders().hasHeaderWithName(tokenConfig.traceHeaderName())) {
                traceId = requestSpec.getHeaders().getValue(tokenConfig.traceHeaderName());
            }

            TokenValidationExecutionContext.recordEvidence(new TokenValidationApiEvidence(
                    requestSpec.getMethod(),
                    requestSpec.getURI(),
                    safeHeaders,
                    "",
                    response.statusCode(),
                    body,
                    safeResponseHeaders,
                    traceId,
                    durationMs
            ));

            String attachment = "Target: " + tokenConfig.describeTarget() + System.lineSeparator()
                    + "Request: " + requestSpec.getMethod() + " " + requestSpec.getURI() + System.lineSeparator()
                    + "Request headers: " + safeHeaders + System.lineSeparator()
                    + "Status: " + response.statusCode() + System.lineSeparator()
                    + "Duration: " + durationMs + " ms" + System.lineSeparator()
                    + "Response body: " + body;
            Allure.addAttachment("Token verification API call", "text/plain",
                    TokenLogSanitizer.redact(attachment), ".txt");

            return response;
        };
    }
}
