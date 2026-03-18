package com.sportstech.api.models;

import lombok.Data;
import java.util.List;

@Data
public class ValidateUsernameResponse {
    private String errorMessage;
    private boolean userNameAlreadyExists;
    private boolean userNameEqualsName;
    private boolean userNameIsNotAlphanumeric;
    private boolean userNameContainsSpace;
    private boolean userNameContainsRestrictedCharacters;
    private List<String> userNameSuggestions;
}
