package com.cal.oauth2.controller.oauth;

import com.cal.oauth2.dto.response.DiscoveryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DiscoveryController {

    private final String issuer;

    public DiscoveryController(@Value("${oauth2.issuer}") String issuer) {
        this.issuer = issuer;
    }

    @GetMapping("/.well-known/openid-configuration")
    public ResponseEntity<DiscoveryResponse> discovery() {
        DiscoveryResponse response = new DiscoveryResponse(
                issuer,
                issuer + "/oauth/token",
                issuer + "/.well-known/jwks.json",
                List.of("token"),
                List.of("client_credentials"),
                List.of("tls_client_auth"),
                List.of("RS256")
        );
        return ResponseEntity.ok(response);
    }
}
