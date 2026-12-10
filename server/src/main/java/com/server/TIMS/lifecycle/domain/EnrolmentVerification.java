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

    @Column(name = "admission_application_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID admissionApplicationId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "profile_confirmed", nullable = false)
    private boolean profileConfirmed;

    @Column(name = "offer_conditions_satisfied", nullable = false)
    private boolean offerConditionsSatisfied = true;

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

    public void beginCentralRegistration(UUID admissionApplicationId, UUID academicPeriodId,
                                         boolean profileConfirmed, boolean offerConditionsSatisfied,
                                         boolean identityVerified, boolean documentsVerified) {
        this.admissionApplicationId = java.util.Objects.requireNonNull(admissionApplicationId, "admissionApplicationId");
        this.academicPeriodId = java.util.Objects.requireNonNull(academicPeriodId, "academicPeriodId");
        this.profileConfirmed = profileConfirmed;
        this.offerConditionsSatisfied = offerConditionsSatisfied;
        this.offerAccepted = true;
        this.identityVerified = identityVerified;
        this.documentsVerified = documentsVerified;
        this.studentNumberAssigned = true;
        this.enrolmentApproved = false;
        this.initialFinanceCleared = false;
        this.status = "IN_PROGRESS";
    }

    public void updateOfferConditions(boolean satisfied, String notes) {
        this.offerConditionsSatisfied = satisfied;
        this.notes = notes;
    }

    public void markFinanciallyCleared() {
        this.initialFinanceCleared = true;
    }

    public void markApproved(UUID actorId, String notes) {
        this.enrolmentApproved = true;
        this.status = "VERIFIED";
        this.verifiedBy = actorId;
        this.verifiedAt = Instant.now();
        if (notes != null && !notes.isBlank()) this.notes = notes;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAdmissionApplicationId() { return admissionApplicationId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public boolean isProfileConfirmed() { return profileConfirmed; }
    public boolean areOfferConditionsSatisfied() { return offerConditionsSatisfied; }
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

    public void updateRegistryChecks(boolean identityVerified, boolean documentsVerified,
                                     boolean offerConditionsSatisfied, String notes) {
        this.identityVerified = identityVerified;
        this.documentsVerified = documentsVerified;
        this.offerConditionsSatisfied = offerConditionsSatisfied;
        this.notes = notes;
        this.enrolmentApproved = false;
        this.initialFinanceCleared = false;
        this.status = "IN_PROGRESS";
        this.verifiedBy = null;
        this.verifiedAt = null;
    }

    public void submitForReview(String notes) {
        this.status = "PENDING_APPROVAL";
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
