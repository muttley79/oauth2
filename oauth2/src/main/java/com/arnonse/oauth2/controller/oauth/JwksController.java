package com.arnonse.oauth2.controller.oauth;

import com.arnonse.oauth2.dto.response.JwksResponse;
import com.arnonse.oauth2.service.JwksService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class JwksController {

    private final JwksService jwksService;

    public JwksController(JwksService jwksService) {
        this.jwksService = jwksService;
    }

    @GetMapping("/.well-known/jwks.json")
    public ResponseEntity<JwksResponse> jwks() {
        return ResponseEntity.ok(jwksService.getJwks());
    }
}
