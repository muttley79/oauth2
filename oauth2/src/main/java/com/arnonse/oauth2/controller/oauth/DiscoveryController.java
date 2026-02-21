package com.arnonse.oauth2.controller.oauth;

import com.arnonse.oauth2.config.IssuerConfig;
import com.arnonse.oauth2.dto.response.DiscoveryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DiscoveryController {

    private final IssuerConfig issuerConfig;

    public DiscoveryController(IssuerConfig issuerConfig) {
        this.issuerConfig = issuerConfig;
    }

    @GetMapping("/.well-known/openid-configuration")
    public ResponseEntity<DiscoveryResponse> discovery() {
        String issuer = issuerConfig.getIssuer();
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
