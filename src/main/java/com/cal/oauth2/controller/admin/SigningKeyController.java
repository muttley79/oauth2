package com.cal.oauth2.controller.admin;

import com.cal.oauth2.dto.request.SigningKeyImportRequest;
import com.cal.oauth2.dto.response.SigningKeyResponse;
import com.cal.oauth2.service.SigningKeyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/signing-keys")
public class SigningKeyController {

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
            @RequestParam(defaultValue = "false") boolean activate) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(SigningKeyResponse.from(signingKeyService.generateKey(kid, activate)));
    }

    @PostMapping("/import")
    public ResponseEntity<SigningKeyResponse> importKey(@Valid @RequestBody SigningKeyImportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(SigningKeyResponse.from(signingKeyService.importKey(request)));
    }

    @PostMapping("/{kid}/activate")
    public ResponseEntity<SigningKeyResponse> activateKey(@PathVariable String kid) {
        return ResponseEntity.ok(SigningKeyResponse.from(signingKeyService.activate(kid)));
    }

    @DeleteMapping("/{kid}")
    public ResponseEntity<Void> deleteKey(@PathVariable String kid) {
        signingKeyService.deleteKey(kid);
        return ResponseEntity.noContent().build();
    }
}
