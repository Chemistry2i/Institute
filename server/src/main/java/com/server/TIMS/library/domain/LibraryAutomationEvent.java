package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "library_automation_events")
public class LibraryAutomationEvent extends InstitutionScopedEntity {
    @Column(name = "loan_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID loanId;

    @Column(name = "event_type", nullable = false, length = 30)
    private String eventType;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LibraryAutomationEvent() {}

    public LibraryAutomationEvent(UUID loanId, String eventType, LocalDate dueOn) {
        this.loanId = loanId;
        this.eventType = eventType;
        this.dueOn = dueOn;
    }

    public UUID getLoanId() { return loanId; }
    public String getEventType() { return eventType; }
    public LocalDate getDueOn() { return dueOn; }
}
