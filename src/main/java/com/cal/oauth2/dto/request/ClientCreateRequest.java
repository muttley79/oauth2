package com.cal.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ClientCreateRequest(
        @NotBlank(message = "Client ID is required") String clientId,
        @NotBlank(message = "Client name is required") String clientName,
        @NotBlank(message = "Certificate fingerprint is required") String certFingerprintSha256,
        String certPem,
        String scopes,
        Boolean enabled,
        Integer tokenTtlSeconds
) {}
