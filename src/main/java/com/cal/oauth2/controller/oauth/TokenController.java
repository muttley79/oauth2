package com.cal.oauth2.controller.oauth;

import com.cal.oauth2.dto.response.TokenResponse;
import com.cal.oauth2.service.TokenService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokenController {

    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping(value = "/oauth/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<TokenResponse> token(
            @RequestParam("grant_type") String grantType,
            @RequestParam(value = "scope", required = false) String scope,
            Authentication authentication) {

        String fingerprint = (String) authentication.getPrincipal();
        TokenResponse response = tokenService.issueToken(fingerprint, grantType, scope);
        return ResponseEntity.ok(response);
    }
}
