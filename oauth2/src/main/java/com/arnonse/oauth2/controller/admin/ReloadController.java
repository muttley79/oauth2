package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.cache.DataCacheManager;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class ReloadController {

    private static final Logger log = LoggerFactory.getLogger(ReloadController.class);

    private final DataCacheManager dataCacheManager;

    public ReloadController(DataCacheManager dataCacheManager) {
        this.dataCacheManager = dataCacheManager;
    }

    @PostMapping("/reload")
    public ResponseEntity<Map<String, Object>> reload(Authentication authentication,
                                                       HttpServletRequest httpRequest) {
        Map<String, Integer> counts = dataCacheManager.forceReload();

        log.atInfo()
                .addKeyValue("event", "cache_reloaded")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} triggered cache reload", authentication.getPrincipal());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ok");
        response.putAll(counts);
        return ResponseEntity.ok(response);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
