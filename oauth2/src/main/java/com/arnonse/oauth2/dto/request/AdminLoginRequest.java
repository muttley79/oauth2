package com.arnonse.oauth2.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminLoginRequest(
        @NotBlank(message = "Username is required") @Size(max = 255) String username,
        @NotBlank(message = "Password is required") @Size(max = 255) String password
) {}
