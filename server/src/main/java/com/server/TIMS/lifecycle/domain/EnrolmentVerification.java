package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "enrolment_verifications")
public class EnrolmentVerification extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "offer_accepted", nullable = false)
    private boolean offerAccepted = true;

    @Column(name = "identity_verified", nullable = false)
    private boolean identityVerified;

    @Column(name = "documents_verified", nullable = false)
    private boolean documentsVerified;

    @Column(name = "student_number_assigned", nullable = false)
    private boolean studentNumberAssigned = true;

    @Column(name = "enrolment_approved", nullable = false)
    private boolean enrolmentApproved;

    @Column(name = "initial_finance_cleared", nullable = false)
    private boolean initialFinanceCleared;

    @Column(nullable = false, length = 30)
    private String status = "IN_PROGRESS";

    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(length = 500)
    private String notes;

    protected EnrolmentVerification() {}

    public EnrolmentVerification(UUID studentId) {
        this.studentId = studentId;
    }

    public UUID getStudentId() { return studentId; }
    public boolean isOfferAccepted() { return offerAccepted; }
    public boolean isIdentityVerified() { return identityVerified; }
    public boolean isDocumentsVerified() { return documentsVerified; }
    public boolean isStudentNumberAssigned() { return studentNumberAssigned; }
    public boolean isEnrolmentApproved() { return enrolmentApproved; }
    public boolean isInitialFinanceCleared() { return initialFinanceCleared; }
    public String getStatus() { return status; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public String getNotes() { return notes; }

    public void updateChecklist(boolean offerAccepted, boolean identityVerified, boolean documentsVerified,
                                boolean studentNumberAssigned, boolean enrolmentApproved,
                                boolean initialFinanceCleared, UUID actorId, String notes) {
        this.offerAccepted = offerAccepted;
        this.identityVerified = identityVerified;
        this.documentsVerified = documentsVerified;
        this.studentNumberAssigned = studentNumberAssigned;
        this.enrolmentApproved = enrolmentApproved;
        this.initialFinanceCleared = initialFinanceCleared;
        this.notes = notes;
        boolean complete = offerAccepted && identityVerified && documentsVerified
            && studentNumberAssigned && enrolmentApproved && initialFinanceCleared;
        this.status = complete ? "VERIFIED" : "IN_PROGRESS";
        this.verifiedBy = complete ? actorId : null;
        this.verifiedAt = complete ? Instant.now() : null;
    }

    public void submitForReview(String notes) {
        this.status = "PENDING_APPROVAL";
        if (notes != null && !notes.isBlank()) {
            this.notes = notes;
        }
    }

    public void approve(UUID actorId, String notes) {
        this.offerAccepted = true;
        this.identityVerified = true;
        this.documentsVerified = true;
        this.studentNumberAssigned = true;
        this.enrolmentApproved = true;
        this.initialFinanceCleared = true;
        this.status = "VERIFIED";
        this.verifiedBy = actorId;
        this.verifiedAt = Instant.now();
        if (notes != null && !notes.isBlank()) {
            this.notes = notes;
        }
    }

    public void reject(String notes) {
        this.enrolmentApproved = false;
        this.status = "REJECTED";
        this.verifiedBy = null;
        this.verifiedAt = null;
        this.notes = notes;
    }
}
