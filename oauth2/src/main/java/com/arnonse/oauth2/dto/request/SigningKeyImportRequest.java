package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SigningKeyImportRequest(
        @NotBlank(message = "Kid is required") @Size(max = 255) String kid,
        @NotBlank(message = "Public key PEM is required") String publicKeyPem,
        @NotBlank(message = "Private key PEM is required") String privateKeyPem,
        Boolean active
) {}
