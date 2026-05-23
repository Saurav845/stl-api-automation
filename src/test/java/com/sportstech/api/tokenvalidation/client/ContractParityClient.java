package com.sportstech.api.tokenvalidation.client;

import io.restassured.response.Response;

public class ContractParityClient {

    private final TokenVerificationClient oldWebFluxClient = TokenVerificationClient.oldWebFlux();
    private final TokenVerificationClient newWebMvcClient = TokenVerificationClient.newWebMvc();

    public ResponsePair verifyBearerToken(String token, String traceId) {
        return new ResponsePair(
                oldWebFluxClient.verifyBearerToken(token, traceId),
                newWebMvcClient.verifyBearerToken(token, traceId));
    }

    public ResponsePair verifyWithoutAuthorization(String traceId) {
        return new ResponsePair(
                oldWebFluxClient.verifyWithoutAuthorization(traceId),
                newWebMvcClient.verifyWithoutAuthorization(traceId));
    }

    public record ResponsePair(Response oldWebFluxResponse, Response newWebMvcResponse) {
    }
}
