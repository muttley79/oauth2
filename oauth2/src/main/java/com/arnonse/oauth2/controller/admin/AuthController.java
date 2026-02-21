package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.dto.request.AdminLoginRequest;
import com.arnonse.oauth2.dto.response.AdminLoginResponse;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.service.AdminTokenService;
import com.arnonse.oauth2.service.LdapAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/admin/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final LdapAuthService ldapAuthService;
    private final AdminTokenService adminTokenService;

    public AuthController(LdapAuthService ldapAuthService, AdminTokenService adminTokenService) {
        this.ldapAuthService = ldapAuthService;
        this.adminTokenService = adminTokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request,
                                                     HttpServletRequest httpRequest) {
        String clientIp = extractClientIp(httpRequest);

        try {
            Optional<String> displayName = ldapAuthService.authenticate(request.username(), request.password());
            if (displayName.isEmpty()) {
                throw new OAuth2Exception(ErrorCode.AUTHENTICATION_FAILED,
                        "Invalid username or password", HttpStatus.UNAUTHORIZED);
            }

            String token = adminTokenService.issueToken(request.username());

            log.atInfo()
                    .addKeyValue("event", "admin_login")
                    .addKeyValue("outcome", "success")
                    .addKeyValue("admin", request.username())
                    .addKeyValue("client_ip", clientIp)
                    .log("Admin {} logged in from {}", request.username(), clientIp);

            return ResponseEntity.ok(new AdminLoginResponse(token, adminTokenService.getTtlSeconds(), displayName.get()));
        } catch (OAuth2Exception ex) {
            log.atInfo()
                    .addKeyValue("event", "admin_login_failed")
                    .addKeyValue("outcome", "failure")
                    .addKeyValue("admin", request.username())
                    .addKeyValue("client_ip", clientIp)
                    .addKeyValue("error", ex.getMessage())
                    .log("Admin {} login failed from {}: {}", request.username(), clientIp, ex.getMessage());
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
