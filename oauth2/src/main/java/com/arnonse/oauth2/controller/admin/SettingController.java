package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.dto.request.SettingUpdateRequest;
import com.arnonse.oauth2.dto.response.SettingResponse;
import com.arnonse.oauth2.entity.ServerSetting;
import com.arnonse.oauth2.service.SettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/settings")
public class SettingController {

    private static final Logger log = LoggerFactory.getLogger(SettingController.class);

    private final SettingService settingService;

    public SettingController(SettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping
    public ResponseEntity<List<SettingResponse>> listSettings() {
        List<SettingResponse> settings = settingService.getAllSettings().stream()
                .map(SettingResponse::from)
                .toList();
        return ResponseEntity.ok(settings);
    }

    @PutMapping("/{key}")
    public ResponseEntity<SettingResponse> updateSetting(@PathVariable String key,
                                                         @Valid @RequestBody SettingUpdateRequest request,
                                                         Authentication authentication,
                                                         HttpServletRequest httpRequest) {
        ServerSetting updated = settingService.updateSetting(key, request);

        log.atInfo()
                .addKeyValue("event", "setting_updated")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("setting_key", key)
                .addKeyValue("new_value", request.value())
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} updated setting {} to {}", authentication.getPrincipal(), key, request.value());

        return ResponseEntity.ok(SettingResponse.from(updated));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
