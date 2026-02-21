package com.arnonse.oauth2.exception;

import org.springframework.http.HttpStatus;

public class OAuth2Exception extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus httpStatus;

    public OAuth2Exception(ErrorCode errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public OAuth2Exception(ErrorCode errorCode, String message) {
        this(errorCode, message, HttpStatus.BAD_REQUEST);
    }

    public ErrorCode getErrorCode() { return errorCode; }
    public HttpStatus getHttpStatus() { return httpStatus; }
}
