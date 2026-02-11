package com.cal.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SettingUpdateRequest(
        @NotBlank(message = "Value is required") String value,
        String description
) {}
