package com.sportstech.api.models;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginRequest {
    private String signUpType;
    private String authMethod;
    private String email;
    private String password;
    private String phoneCode;
    private String phone;
    private String otp;
    private String socialId;
}