package com.arnonse.oauth2.controller.oauth;

import com.arnonse.oauth2.dto.response.TokenIssuanceResult;
import com.arnonse.oauth2.dto.response.TokenResponse;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokenController {

    private static final Logger log = LoggerFactory.getLogger(TokenController.class);

    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping(value = "/oauth/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<TokenResponse> token(
            @RequestParam("grant_type") String grantType,
            @RequestParam("client_id") String clientId,
            @RequestParam(value = "scope", required = false) String scope,
            Authentication authentication,
            HttpServletRequest request) {

        String fingerprint = (String) authentication.getPrincipal();
        String clientIp = extractClientIp(request);

        try {
            TokenIssuanceResult result = tokenService.issueToken(clientId, fingerprint, grantType, scope);

            log.atInfo()
                    .addKeyValue("event", "token_issued")
                    .addKeyValue("outcome", "success")
                    .addKeyValue("client_id", result.clientId())
                    .addKeyValue("grant_type", grantType)
                    .addKeyValue("scope", result.grantedScope())
                    .addKeyValue("jti", result.jti())
                    .addKeyValue("kid", result.kid())
                    .addKeyValue("ttl_seconds", result.ttlSeconds())
                    .addKeyValue("client_ip", clientIp)
                    .addKeyValue("cert_fingerprint", fingerprint)
                    .log("Token issued for client {} by cert {} (scope={}, jti={})", result.clientId(), fingerprint, result.grantedScope(), result.jti());

            return ResponseEntity.ok(result.tokenResponse());
        } catch (OAuth2Exception ex) {
            log.atInfo()
                    .addKeyValue("event", "token_denied")
                    .addKeyValue("outcome", "failure")
                    .addKeyValue("error_code", ex.getErrorCode().getCode())
                    .addKeyValue("error_message", ex.getMessage())
                    .addKeyValue("client_id", clientId)
                    .addKeyValue("grant_type", grantType)
                    .addKeyValue("requested_scope", scope)
                    .addKeyValue("client_ip", clientIp)
                    .addKeyValue("cert_fingerprint", fingerprint)
                    .log("Token denied for client {}: {}", clientId, ex.getErrorCode().getCode());
            throw ex;
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
