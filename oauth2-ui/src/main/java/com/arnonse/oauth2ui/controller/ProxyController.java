package com.arnonse.oauth2ui.controller;

import com.arnonse.oauth2ui.config.BackendConfig;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Set;

@RestController
public class ProxyController {

    private static final Logger log = LoggerFactory.getLogger(ProxyController.class);

    private static final Set<String> STRIPPED_HEADERS = Set.of(
            "host", "connection", "keep-alive", "proxy-authenticate",
            "proxy-authorization", "te", "trailers", "transfer-encoding", "upgrade",
            "origin", "referer"
    );

    private final BackendConfig backendConfig;
    private final RestClient restClient;

    public ProxyController(BackendConfig backendConfig, RestClient proxyRestClient) {
        this.backendConfig = backendConfig;
        this.restClient = proxyRestClient;
    }

    @RequestMapping("/proxy/**")
    public ResponseEntity<byte[]> proxy(
            HttpServletRequest request,
            @RequestBody(required = false) byte[] body) {

        String path = extractPath(request);
        String query = request.getQueryString();
        String targetUrl = backendConfig.getUrl() + path + (query != null ? "?" + query : "");
        String method = request.getMethod();
        String clientIp = extractClientIp(request);
        long startTime = System.currentTimeMillis();

        try {
            var requestSpec = restClient.method(
                    org.springframework.http.HttpMethod.valueOf(method))
                    .uri(targetUrl);

            // Forward headers, filtering hop-by-hop
            var headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                if (!STRIPPED_HEADERS.contains(headerName.toLowerCase())) {
                    var values = request.getHeaders(headerName);
                    while (values.hasMoreElements()) {
                        requestSpec = requestSpec.header(headerName, values.nextElement());
                    }
                }
            }

            if (body != null && body.length > 0) {
                requestSpec = requestSpec.body(body);
            }

            ResponseEntity<byte[]> response = requestSpec.exchange((req, res) -> {
                HttpHeaders responseHeaders = new HttpHeaders();
                res.getHeaders().forEach((name, values) -> {
                    if (!STRIPPED_HEADERS.contains(name.toLowerCase())) {
                        responseHeaders.addAll(name, values);
                    }
                });
                byte[] responseBody = res.getBody().readAllBytes();
                return ResponseEntity.status(res.getStatusCode())
                        .headers(responseHeaders)
                        .body(responseBody);
            });

            long durationMs = System.currentTimeMillis() - startTime;
            log.atInfo()
                    .addKeyValue("event", "proxy_request")
                    .addKeyValue("method", method)
                    .addKeyValue("path", path)
                    .addKeyValue("status", response.getStatusCode().value())
                    .addKeyValue("client_ip", clientIp)
                    .addKeyValue("duration_ms", durationMs)
                    .log("Proxy {} {}", method, path);

            return response;
        } catch (RestClientException e) {
            long durationMs = System.currentTimeMillis() - startTime;
            log.atWarn()
                    .addKeyValue("event", "proxy_error")
                    .addKeyValue("method", method)
                    .addKeyValue("path", path)
                    .addKeyValue("client_ip", clientIp)
                    .addKeyValue("duration_ms", durationMs)
                    .addKeyValue("error", e.getMessage())
                    .log("Proxy error {} {}", method, path);

            return ResponseEntity.status(502)
                    .body(("{\"error\":\"Backend connection failed: " + e.getMessage() + "\"}").getBytes());
        }
    }

    private String extractPath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        return requestUri.substring("/proxy".length());
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
