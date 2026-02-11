package com.cal.oauth2.controller.admin;

import com.cal.oauth2.dto.request.AdminLoginRequest;
import com.cal.oauth2.dto.response.AdminLoginResponse;
import com.cal.oauth2.exception.ErrorCode;
import com.cal.oauth2.exception.OAuth2Exception;
import com.cal.oauth2.service.AdminTokenService;
import com.cal.oauth2.service.LdapAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AuthController {

    private final LdapAuthService ldapAuthService;
    private final AdminTokenService adminTokenService;

    public AuthController(LdapAuthService ldapAuthService, AdminTokenService adminTokenService) {
        this.ldapAuthService = ldapAuthService;
        this.adminTokenService = adminTokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request) {
        boolean authenticated = ldapAuthService.authenticate(request.username(), request.password());
        if (!authenticated) {
            throw new OAuth2Exception(ErrorCode.AUTHENTICATION_FAILED,
                    "Invalid username or password", HttpStatus.UNAUTHORIZED);
        }

        String token = adminTokenService.issueToken(request.username());
        return ResponseEntity.ok(new AdminLoginResponse(token, adminTokenService.getTtlSeconds()));
    }
}
