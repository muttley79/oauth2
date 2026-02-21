package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ClientUpdateRequest(
        @Size(min = 1, max = 255) String clientName,
        @Size(min = 1, max = 150) String certFingerprintSha256,
        String certPem,
        @Size(max = 1000) String scopes,
        Boolean enabled,
        @Positive Integer tokenTtlSeconds
) {}
