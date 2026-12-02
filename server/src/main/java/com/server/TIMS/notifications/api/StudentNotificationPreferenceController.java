package com.server.TIMS.notifications.api;

import com.server.TIMS.notifications.application.NotificationPreferenceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/students/me/notification-preferences")
public class StudentNotificationPreferenceController {
    private final NotificationPreferenceService service;

    public StudentNotificationPreferenceController(NotificationPreferenceService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('communications:self:preferences')")
    public NotificationPreferenceDtos.Response current() {
        return service.current();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('communications:self:preferences')")
    public NotificationPreferenceDtos.Response update(
        @Valid @RequestBody NotificationPreferenceDtos.UpdateRequest request) {
        return service.update(request);
    }
}
