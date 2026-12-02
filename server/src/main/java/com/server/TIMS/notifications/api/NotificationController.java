package com.server.TIMS.notifications.api;

import com.server.TIMS.notifications.application.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('communications:write')")
    public ResponseEntity<NotificationDtos.Response> create(@Valid @RequestBody NotificationDtos.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('communications:read')")
    public List<NotificationDtos.Response> list() {
        return service.list();
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("hasAuthority('communications:write')")
    public NotificationDtos.Response retry(@PathVariable UUID id) {
        return service.retry(id);
    }
}
