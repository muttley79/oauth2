package com.arnonse.oauth2.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OAuth2ErrorResponse(
        String error,
        @JsonProperty("error_description") String errorDescription
) {}
