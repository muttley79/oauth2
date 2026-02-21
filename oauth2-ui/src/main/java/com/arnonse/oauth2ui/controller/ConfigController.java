package com.arnonse.oauth2ui.controller;

import com.arnonse.oauth2ui.config.BackendConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConfigController {

    private final BackendConfig backendConfig;

    public ConfigController(BackendConfig backendConfig) {
        this.backendConfig = backendConfig;
    }

    @GetMapping("/api/ui/config")
    public UiConfig getConfig() {
        return new UiConfig(backendConfig.getEnvironment(), backendConfig.getPublicUrl());
    }

    public record UiConfig(String environment, String publicUrl) {}
}
