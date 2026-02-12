package com.cal.oauth2.dto.response;

public record AdminLoginResponse(
        String token,
        long expiresIn,
        String displayName
) {}
