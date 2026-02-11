package com.cal.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SigningKeyImportRequest(
        @NotBlank(message = "Kid is required") String kid,
        @NotBlank(message = "Public key PEM is required") String publicKeyPem,
        @NotBlank(message = "Private key PEM is required") String privateKeyPem,
        Boolean active
) {}
