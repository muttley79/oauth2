package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScopeCreateRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255)
        @Pattern(regexp = "^[a-zA-Z0-9_\\-.]+$",
                message = "Name must contain only letters, digits, hyphens, underscores, and dots")
        String name,
        @NotBlank(message = "Audience is required") @Size(max = 1000) String audience,
        @Size(max = 2000) String description
) {}
