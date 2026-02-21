package com.arnonse.oauth2.controller.admin;

import com.arnonse.oauth2.dto.request.ClientCreateRequest;
import com.arnonse.oauth2.dto.request.ClientUpdateRequest;
import com.arnonse.oauth2.dto.response.ClientResponse;
import com.arnonse.oauth2.entity.OAuthClient;
import com.arnonse.oauth2.service.ClientService;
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
@RequestMapping("/api/admin/clients")
public class ClientController {

    private static final Logger log = LoggerFactory.getLogger(ClientController.class);

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public ResponseEntity<List<ClientResponse>> listClients() {
        List<ClientResponse> clients = clientService.getAllClients().stream()
                .map(ClientResponse::from)
                .toList();
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClientResponse> getClient(@PathVariable String id) {
        return ResponseEntity.ok(ClientResponse.from(clientService.getClientById(id)));
    }

    @PostMapping
    public ResponseEntity<ClientResponse> createClient(@Valid @RequestBody ClientCreateRequest request,
                                                        Authentication authentication,
                                                        HttpServletRequest httpRequest) {
        OAuthClient created = clientService.createClient(request, (String) authentication.getPrincipal());

        log.atInfo()
                .addKeyValue("event", "client_created")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("client_id", created.getClientId())
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} created client {}", authentication.getPrincipal(), created.getClientId());

        return ResponseEntity.status(HttpStatus.CREATED).body(ClientResponse.from(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClientResponse> updateClient(@PathVariable String id,
                                                       @Valid @RequestBody ClientUpdateRequest request,
                                                       Authentication authentication,
                                                       HttpServletRequest httpRequest) {
        OAuthClient updated = clientService.updateClient(id, request);

        log.atInfo()
                .addKeyValue("event", "client_updated")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("client_id", id)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} updated client {}", authentication.getPrincipal(), id);

        return ResponseEntity.ok(ClientResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClient(@PathVariable String id,
                                              Authentication authentication,
                                              HttpServletRequest httpRequest) {
        clientService.deleteClient(id);

        log.atInfo()
                .addKeyValue("event", "client_deleted")
                .addKeyValue("admin", authentication.getPrincipal())
                .addKeyValue("client_id", id)
                .addKeyValue("client_ip", extractClientIp(httpRequest))
                .log("Admin {} deleted client {}", authentication.getPrincipal(), id);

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
