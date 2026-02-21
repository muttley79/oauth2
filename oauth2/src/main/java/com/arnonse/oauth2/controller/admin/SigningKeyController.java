package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.dto.request.SigningKeyImportRequest;
import com.arnonse.oauth2.dto.response.SigningKeyResponse;
import com.arnonse.oauth2.entity.SigningKey;
import com.arnonse.oauth2.service.SigningKeyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/signing-keys")
public class SigningKeyController {

    private static final Logger log = LoggerFactory.getLogger(SigningKeyController.class);

    private final SigningKeyService signingKeyService;

    public SigningKeyController(SigningKeyService signingKeyService) {
        this.signingKeyService = signingKeyService;
    }

    @GetMapping
    public ResponseEntity<List<SigningKeyResponse>> listKeys() {
        List<SigningKeyResponse> keys = signingKeyService.getAllKeys().stream()
                .map(SigningKeyResponse::from)
                .toList();
        return ResponseEntity.ok(keys);
    }

    @PostMapping("/generate")
    public ResponseEntity<SigningKeyResponse> generateKey(
            @RequestParam String kid,
            @RequestParam(defaultValue = "false") boolean activate,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        SigningKey generated = signingKeyService.generateKey(kid, activate, (String) authentication.getPrincipal());

        log.atInfo()
                .addKeyValue("event", "key_generated")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("kid", kid)
                .addKeyValue("activate", activate)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} generated key {} (activate={})", authentication.getPrincipal(), kid, activate);

        return ResponseEntity.status(HttpStatus.CREATED).body(SigningKeyResponse.from(generated));
    }

    @PostMapping("/import")
    public ResponseEntity<SigningKeyResponse> importKey(@Valid @RequestBody SigningKeyImportRequest request,
                                                        Authentication authentication,
                                                        HttpServletRequest httpRequest) {
        SigningKey imported = signingKeyService.importKey(request, (String) authentication.getPrincipal());

        log.atInfo()
                .addKeyValue("event", "key_imported")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("kid", request.kid())
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} imported key {}", authentication.getPrincipal(), request.kid());

        return ResponseEntity.status(HttpStatus.CREATED).body(SigningKeyResponse.from(imported));
    }

    @PostMapping("/{kid}/activate")
    public ResponseEntity<SigningKeyResponse> activateKey(@PathVariable String kid,
                                                          Authentication authentication,
                                                          HttpServletRequest httpRequest) {
        SigningKey activated = signingKeyService.activate(kid);

        log.atInfo()
                .addKeyValue("event", "key_activated")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("kid", kid)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} activated key {}", authentication.getPrincipal(), kid);

        return ResponseEntity.ok(SigningKeyResponse.from(activated));
    }

    @DeleteMapping("/{kid}")
    public ResponseEntity<Void> deleteKey(@PathVariable String kid,
                                           Authentication authentication,
                                           HttpServletRequest httpRequest) {
        signingKeyService.deleteKey(kid);

        log.atInfo()
                .addKeyValue("event", "key_deleted")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("kid", kid)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} deleted key {}", authentication.getPrincipal(), kid);

        return ResponseEntity.noContent().build();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
