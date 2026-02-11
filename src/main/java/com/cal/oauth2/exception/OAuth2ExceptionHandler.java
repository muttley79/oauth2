package com.cal.oauth2.exception;

import com.cal.oauth2.dto.response.OAuth2ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(basePackages = "com.cal.oauth2.controller.oauth")
@Order(1)
public class OAuth2ExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2ExceptionHandler.class);

    @ExceptionHandler(OAuth2Exception.class)
    public ResponseEntity<OAuth2ErrorResponse> handleOAuth2Exception(OAuth2Exception ex) {
        log.debug("OAuth2 error: {} - {}", ex.getErrorCode().getCode(), ex.getMessage());
        OAuth2ErrorResponse body = new OAuth2ErrorResponse(
                ex.getErrorCode().getCode(),
                ex.getMessage()
        );
        return ResponseEntity.status(ex.getHttpStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<OAuth2ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error in OAuth2 endpoint", ex);
        OAuth2ErrorResponse body = new OAuth2ErrorResponse("server_error", "Internal server error");
        return ResponseEntity.internalServerError().body(body);
    }
}
