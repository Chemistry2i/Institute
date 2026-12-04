package com.server.TIMS.notifications.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "notification_templates", uniqueConstraints = {
    @UniqueConstraint(name = "uq_notification_templates_key", columnNames = {"institution_id", "template_key"})
})
public class NotificationTemplate extends InstitutionScopedEntity {
    @Column(name = "template_key", nullable = false, length = 60)
    private String templateKey;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationCategory category;

    @Column(name = "subject_template", nullable = false, length = 150)
    private String subjectTemplate;

    @Column(name = "body_template", nullable = false, length = 4000)
    private String bodyTemplate;

    @Column(name = "allowed_variables", nullable = false, length = 2000)
    private String allowedVariables;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected NotificationTemplate() {}

    public NotificationTemplate(String templateKey, String name, NotificationCategory category,
                                String subjectTemplate, String bodyTemplate, List<String> allowedVariables) {
        this.templateKey = templateKey;
        this.name = name;
        this.category = category;
        this.subjectTemplate = subjectTemplate;
        this.bodyTemplate = bodyTemplate;
        this.allowedVariables = String.join(",", allowedVariables);
    }

    public String getTemplateKey() { return templateKey; }
    public String getName() { return name; }
    public NotificationCategory getCategory() { return category; }
    public String getSubjectTemplate() { return subjectTemplate; }
    public String getBodyTemplate() { return bodyTemplate; }
    public List<String> getAllowedVariables() {
        return allowedVariables.isBlank() ? List.of() : List.of(allowedVariables.split(","));
    }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public int getVersion() { return version; }

    public void update(String templateKey, String name, NotificationCategory category, String subjectTemplate,
                       String bodyTemplate, List<String> allowedVariables) {
        this.templateKey = templateKey;
        this.name = name;
        this.category = category;
        this.subjectTemplate = subjectTemplate;
        this.bodyTemplate = bodyTemplate;
        this.allowedVariables = String.join(",", allowedVariables);
        this.updatedAt = Instant.now();
        this.version++;
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }
}
