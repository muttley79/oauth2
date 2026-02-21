package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SettingUpdateRequest(
        @NotBlank(message = "Value is required") @Size(max = 1000) String value,
        @Size(max = 2000) String description
) {}
