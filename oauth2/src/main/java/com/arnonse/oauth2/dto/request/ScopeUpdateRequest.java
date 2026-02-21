package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.Size;

public record ScopeUpdateRequest(
        @Size(min = 1, max = 1000) String audience,
        @Size(max = 2000) String description
) {}
