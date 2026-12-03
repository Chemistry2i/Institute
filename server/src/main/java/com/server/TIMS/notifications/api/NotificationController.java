package com.server.TIMS.notifications.api;

import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.notifications.application.NotificationPreferenceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationService service;
    private final NotificationPreferenceService preferenceService;
    private final String smsDeliveryToken;

    public NotificationController(NotificationService service, NotificationPreferenceService preferenceService,
                                  @Value("${app.notifications.africastalking.delivery-callback-token:}") String smsDeliveryToken) {
        this.service = service;
        this.preferenceService = preferenceService;
        this.smsDeliveryToken = smsDeliveryToken;
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('communications:read')")
    public List<NotificationDtos.TemplateResponse> templates() {
        return service.templates();
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('communications:write')")
    public ResponseEntity<NotificationDtos.TemplateResponse> createTemplate(
        @Valid @RequestBody NotificationDtos.TemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTemplate(request));
    }

    @PutMapping("/templates/{id}")
    @PreAuthorize("hasAuthority('communications:write')")
    public NotificationDtos.TemplateResponse updateTemplate(
        @PathVariable UUID id, @Valid @RequestBody NotificationDtos.TemplateRequest request) {
        return service.updateTemplate(id, request);
    }

    @PatchMapping("/templates/{id}/active")
    @PreAuthorize("hasAuthority('communications:write')")
    public NotificationDtos.TemplateResponse setTemplateActive(@PathVariable UUID id, @RequestParam boolean active) {
        return service.setTemplateActive(id, active);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('communications:write')")
    public ResponseEntity<NotificationDtos.Response> create(
        @Valid @RequestBody NotificationDtos.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('communications:read')")
    public List<NotificationDtos.Response> list() {
        return service.list();
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAuthority('communications:read')")
    public NotificationDtos.DeliveryHistoryResponse history(@PathVariable UUID id) {
        return service.history(id);
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("hasAuthority('communications:write')")
    public NotificationDtos.Response retry(@PathVariable UUID id) {
        return service.retry(id);
    }

    @GetMapping("/me")
    public List<NotificationDtos.Response> inbox() {
        return service.inbox();
    }

    @GetMapping("/me/unread-count")
    public long unreadCount() {
        return service.unreadCount();
    }

    @PatchMapping("/me/{id}/read")
    public NotificationDtos.Response markRead(@PathVariable UUID id, @RequestParam boolean read) {
        return service.markRead(id, read);
    }

    @GetMapping("/me/preferences")
    public NotificationPreferenceDtos.Response myPreferences() {
        return preferenceService.current();
    }

    @PutMapping("/me/preferences")
    public NotificationPreferenceDtos.Response updateMyPreferences(
        @Valid @RequestBody NotificationPreferenceDtos.UpdateRequest request) {
        return preferenceService.update(request);
    }

    @GetMapping("/schedules")
    @PreAuthorize("hasAuthority('communications:read')")
    public List<NotificationDtos.ScheduleResponse> schedules() {
        return service.schedules();
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAuthority('communications:write')")
    public ResponseEntity<NotificationDtos.ScheduleResponse> createSchedule(
        @Valid @RequestBody NotificationDtos.ScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSchedule(request));
    }

    @DeleteMapping("/schedules/{id}")
    @PreAuthorize("hasAuthority('communications:write')")
    public NotificationDtos.ScheduleResponse cancelSchedule(@PathVariable UUID id) {
        return service.cancelSchedule(id);
    }

    @PostMapping("/providers/africastalking/delivery-report")
    public ResponseEntity<Void> smsDeliveryReport(
        @RequestParam String token, @RequestParam String id, @RequestParam String status,
        @RequestParam(required = false) String failureReason) {
        if (smsDeliveryToken.isBlank() || !MessageDigest.isEqual(
            smsDeliveryToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        service.recordSmsDeliveryReport(id, status, failureReason);
        return ResponseEntity.noContent().build();
    }
}
