package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.dto.request.ScopeCreateRequest;
import com.arnonse.oauth2.dto.request.ScopeUpdateRequest;
import com.arnonse.oauth2.dto.response.ScopeResponse;
import com.arnonse.oauth2.entity.ScopeDefinition;
import com.arnonse.oauth2.service.ScopeService;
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
@RequestMapping("/api/admin/scopes")
public class ScopeController {

    private static final Logger log = LoggerFactory.getLogger(ScopeController.class);

    private final ScopeService scopeService;

    public ScopeController(ScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @GetMapping
    public ResponseEntity<List<ScopeResponse>> listScopes() {
        List<ScopeResponse> scopes = scopeService.getAllScopes().stream()
                .map(ScopeResponse::from)
                .toList();
        return ResponseEntity.ok(scopes);
    }

    @GetMapping("/{name}")
    public ResponseEntity<ScopeResponse> getScope(@PathVariable String name) {
        return ResponseEntity.ok(ScopeResponse.from(scopeService.getScope(name)));
    }

    @PostMapping
    public ResponseEntity<ScopeResponse> createScope(@Valid @RequestBody ScopeCreateRequest request,
                                                      Authentication authentication,
                                                      HttpServletRequest httpRequest) {
        ScopeDefinition created = scopeService.createScope(request, (String) authentication.getPrincipal());

        log.atInfo()
                .addKeyValue("event", "scope_created")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("scope_name", created.getName())
                .addKeyValue("audience", created.getAudience())
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} created scope {}", authentication.getPrincipal(), created.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(ScopeResponse.from(created));
    }

    @PutMapping("/{name}")
    public ResponseEntity<ScopeResponse> updateScope(@PathVariable String name,
                                                      @Valid @RequestBody ScopeUpdateRequest request,
                                                      Authentication authentication,
                                                      HttpServletRequest httpRequest) {
        ScopeDefinition updated = scopeService.updateScope(name, request);

        log.atInfo()
                .addKeyValue("event", "scope_updated")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("scope_name", name)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} updated scope {}", authentication.getPrincipal(), name);

        return ResponseEntity.ok(ScopeResponse.from(updated));
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<Void> deleteScope(@PathVariable String name,
                                             Authentication authentication,
                                             HttpServletRequest httpRequest) {
        scopeService.deleteScope(name);

        log.atInfo()
                .addKeyValue("event", "scope_deleted")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("scope_name", name)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} deleted scope {}", authentication.getPrincipal(), name);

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
