package com.sportstech.api.models;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PersonaRequest {
    private String email;
}
