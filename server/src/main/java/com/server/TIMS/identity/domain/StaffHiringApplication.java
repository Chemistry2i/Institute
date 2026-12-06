package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "staff_hiring_applications")
public class StaffHiringApplication extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "vacancy_id", nullable = false, length = 36)
    private UUID vacancyId;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(name = "cover_letter", nullable = false, length = 3000)
    private String coverLetter;

    @Column(nullable = false, length = 20)
    private String status = "SUBMITTED";

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "employee_number", length = 30)
    private String employeeNumber;

    @Column(name = "job_title", length = 100)
    private String jobTitle;

    @Column(name = "access_role_names", length = 1000)
    private String accessRoleNames;

    @Column(name = "access_roles_assigned_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accessRolesAssignedBy;

    @Column(length = 100)
    private String department;

    @Column(name = "employment_type", length = 30)
    private String employmentType;

    @Column(name = "contract_type", length = 30)
    private String contractType;

    @Column(name = "contract_reference", length = 80)
    private String contractReference;

    @Column(name = "contract_notes", length = 1000)
    private String contractNotes;

    @Column(name = "starts_on")
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(name = "probation_ends_on")
    private LocalDate probationEndsOn;

    @Column(name = "offer_token_hash", length = 64)
    private String offerTokenHash;

    @Column(name = "offer_expires_at")
    private Instant offerExpiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    protected StaffHiringApplication() {}

    public StaffHiringApplication(UUID vacancyId, String firstName, String lastName,
                                  String email, String phone, String coverLetter) {
        this.vacancyId = vacancyId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.coverLetter = coverLetter;
    }

    public void shortlist(String note, UUID actorId) {
        requireStatus("SUBMITTED");
        status = "SHORTLISTED";
        decisionNote = note;
        reviewedBy = actorId;
    }

    public void reject(String note, UUID actorId) {
        if (!"SUBMITTED".equals(status) && !"SHORTLISTED".equals(status)
            && !"INTERVIEWED".equals(status)) {
            throw new IllegalStateException("This application cannot be rejected in its current stage");
        }
        status = "REJECTED";
        decisionNote = note;
        reviewedBy = actorId;
        clearOfferToken();
    }

    public void markInterviewed(String note, UUID actorId) {
        requireStatus("SHORTLISTED");
        status = "INTERVIEWED";
        decisionNote = note;
        reviewedBy = actorId;
    }

    public void offer(String employeeNumber, String jobTitle, String department, List<String> roleNames,
                      String employmentType,
                      String contractType, String contractReference, String contractNotes,
                      LocalDate startsOn, LocalDate endsOn, LocalDate probationEndsOn,
                      String tokenHash, Instant expiresAt, UUID actorId) {
        if (!"INTERVIEWED".equals(status) && !"OFFERED".equals(status)) {
            throw new IllegalStateException("Only interviewed candidates can receive an offer");
        }
        if (roleNames == null || roleNames.isEmpty()) {
            throw new IllegalArgumentException("At least one access role must be assigned with the offer");
        }
        this.employeeNumber = employeeNumber;
        this.jobTitle = jobTitle;
        this.department = department;
        this.accessRoleNames = String.join("|", roleNames);
        this.accessRolesAssignedBy = actorId;
        this.employmentType = employmentType;
        this.contractType = contractType;
        this.contractReference = contractReference;
        this.contractNotes = contractNotes;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.probationEndsOn = probationEndsOn;
        this.offerTokenHash = tokenHash;
        this.offerExpiresAt = expiresAt;
        this.status = "OFFERED";
        this.reviewedBy = actorId;
        this.decisionNote = "Offer issued; awaiting candidate acceptance";
    }

    public void accept(UUID accountId) {
        requireStatus("OFFERED");
        status = "ACCEPTED";
        acceptedAt = Instant.now();
        staffAccountId = accountId;
        clearOfferToken();
    }

    public void assignAccessRoles(List<String> roleNames, UUID actorId) {
        if (!"OFFERED".equals(status) && !"ACCEPTED".equals(status)) {
            throw new IllegalStateException("Access roles can only be assigned to an offer or accepted hire");
        }
        if (roleNames == null || roleNames.isEmpty()) {
            throw new IllegalArgumentException("At least one access role is required");
        }
        accessRoleNames = String.join("|", roleNames);
        accessRolesAssignedBy = actorId;
    }

    public void decline() {
        requireStatus("OFFERED");
        status = "DECLINED";
        clearOfferToken();
    }

    public boolean offerExpired(Instant now) {
        return offerExpiresAt == null || !offerExpiresAt.isAfter(now);
    }

    private void requireStatus(String expected) {
        if (!expected.equals(status)) {
            throw new IllegalStateException("Application must be in " + expected + " status");
        }
    }

    private void clearOfferToken() {
        offerTokenHash = null;
        offerExpiresAt = null;
    }

    public UUID getVacancyId() { return vacancyId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCoverLetter() { return coverLetter; }
    public String getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public String getEmployeeNumber() { return employeeNumber; }
    public String getJobTitle() { return jobTitle; }
    public List<String> getAccessRoleNames() {
        return accessRoleNames == null || accessRoleNames.isBlank()
            ? List.of() : Arrays.asList(accessRoleNames.split("\\|"));
    }
    public UUID getAccessRolesAssignedBy() { return accessRolesAssignedBy; }
    public String getDepartment() { return department; }
    public String getEmploymentType() { return employmentType; }
    public String getContractType() { return contractType; }
    public String getContractReference() { return contractReference; }
    public String getContractNotes() { return contractNotes; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public LocalDate getProbationEndsOn() { return probationEndsOn; }
    public String getOfferTokenHash() { return offerTokenHash; }
    public Instant getOfferExpiresAt() { return offerExpiresAt; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public UUID getStaffAccountId() { return staffAccountId; }
}
