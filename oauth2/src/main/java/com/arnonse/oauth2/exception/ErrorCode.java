package com.arnonse.oauth2.exception;

public enum ErrorCode {
    INVALID_CLIENT("invalid_client"),
    INVALID_GRANT("invalid_grant"),
    INVALID_REQUEST("invalid_request"),
    INVALID_SCOPE("invalid_scope"),
    UNAUTHORIZED_CLIENT("unauthorized_client"),
    UNSUPPORTED_GRANT_TYPE("unsupported_grant_type"),
    SERVER_ERROR("server_error"),
    NO_ACTIVE_KEY("no_active_key"),
    NOT_FOUND("not_found"),
    CONFLICT("conflict"),
    VALIDATION_ERROR("validation_error"),
    AUTHENTICATION_FAILED("authentication_failed");

    private final String code;

    ErrorCode(String code) {
        this.code = code;
    }

    public String getCode() { return code; }
}
