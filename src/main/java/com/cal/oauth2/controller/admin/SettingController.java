package com.cal.oauth2.controller.admin;

import com.cal.oauth2.dto.request.SettingUpdateRequest;
import com.cal.oauth2.dto.response.SettingResponse;
import com.cal.oauth2.service.SettingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/settings")
public class SettingController {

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
                                                         @Valid @RequestBody SettingUpdateRequest request) {
        return ResponseEntity.ok(SettingResponse.from(settingService.updateSetting(key, request)));
    }
}
