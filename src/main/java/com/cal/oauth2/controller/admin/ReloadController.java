package com.cal.oauth2.controller.admin;

import com.cal.oauth2.cache.DataCacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class ReloadController {

    private final DataCacheManager dataCacheManager;

    public ReloadController(DataCacheManager dataCacheManager) {
        this.dataCacheManager = dataCacheManager;
    }

    @PostMapping("/reload")
    public ResponseEntity<Map<String, Object>> reload() {
        Map<String, Integer> counts = dataCacheManager.forceReload();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ok");
        response.putAll(counts);
        return ResponseEntity.ok(response);
    }
}
