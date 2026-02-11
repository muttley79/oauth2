package com.cal.oauth2.dto.request;

public record TokenRequest(
        String grant_type,
        String scope
) {}
