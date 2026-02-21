package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ClientCreateRequest(
        @NotBlank(message = "Client ID is required") @Size(max = 255) String clientId,
        @NotBlank(message = "Client name is required") @Size(max = 255) String clientName,
        @NotBlank(message = "Certificate fingerprint is required") @Size(max = 150) String certFingerprintSha256,
        String certPem,
        @Size(max = 1000) String scopes,
        Boolean enabled,
        @Positive Integer tokenTtlSeconds
) {}
