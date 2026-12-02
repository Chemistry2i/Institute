package com.server.TIMS.admissions.domain;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "admission_applications", uniqueConstraints = {
    @UniqueConstraint(name = "uq_admission_applications_institution_reference", columnNames = {"institution_id", "reference"})
})
public class AdmissionApplication extends InstitutionScopedEntity {
    @Column(nullable = false, length = 30)
    private String reference;

    @Column(name = "applicant_token_hash", nullable = false, length = 64)
    private String applicantTokenHash;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "middle_name", length = 80)
    private String middleName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(nullable = false, length = 40)
    private String phone;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 30)
    private String gender;

    @Column(nullable = false, length = 80)
    private String nationality;

    @Column(length = 100)
    private String district;

    @Column(nullable = false, length = 180)
    private String location;

    @Column(name = "kin_first_name", nullable = false, length = 80)
    private String kinFirstName;

    @Column(name = "kin_middle_name", length = 80)
    private String kinMiddleName;

    @Column(name = "kin_last_name", nullable = false, length = 80)
    private String kinLastName;

    @Column(name = "kin_relationship", nullable = false, length = 40)
    private String kinRelationship;

    @Column(name = "kin_phone", nullable = false, length = 40)
    private String kinPhone;

    @Column(name = "kin_email", length = 180)
    private String kinEmail;

    @Column(name = "previous_institution", nullable = false, length = 180)
    private String previousInstitution;

    @Column(nullable = false, length = 120)
    private String qualification;

    @Column(name = "completion_year", nullable = false)
    private int completionYear;

    @Column(nullable = false, length = 80)
    private String intake;

    @Column(name = "study_mode", nullable = false, length = 30)
    private String studyMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AdmissionStage stage = AdmissionStage.SUBMITTED;

    @Column(name = "identity_verified", nullable = false)
    private boolean identityVerified;

    @Column(name = "fees_cleared", nullable = false)
    private boolean feesCleared;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offered_choice_id")
    private AdmissionProgrammeChoice offeredChoice;

    @Column(name = "offer_expires_on")
    private LocalDate offerExpiresOn;

    @Column(name = "student_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionProgrammeChoice> choices = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionAcademicResult> academicResults = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionDocument> documents = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionHistoryEntry> history = new ArrayList<>();

    protected AdmissionApplication() {
    }

    public AdmissionApplication(String reference, String applicantTokenHash, String firstName, String middleName,
                                String lastName, String email, String phone, LocalDate dateOfBirth, String gender,
                                String nationality, String district, String location, String kinFirstName,
                                String kinMiddleName, String kinLastName, String kinRelationship, String kinPhone,
                                String kinEmail, String previousInstitution, String qualification, int completionYear,
                                String intake, String studyMode) {
        this.reference = reference;
        this.applicantTokenHash = applicantTokenHash;
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.nationality = nationality;
        this.district = district;
        this.location = location;
        this.kinFirstName = kinFirstName;
        this.kinMiddleName = kinMiddleName;
        this.kinLastName = kinLastName;
        this.kinRelationship = kinRelationship;
        this.kinPhone = kinPhone;
        this.kinEmail = kinEmail;
        this.previousInstitution = previousInstitution;
        this.qualification = qualification;
        this.completionYear = completionYear;
        this.intake = intake;
        this.studyMode = studyMode;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void addChoice(Programme programme, int priority) {
        choices.add(new AdmissionProgrammeChoice(this, programme, priority));
    }

    public void addAcademicResult(String subject, String grade, String examinationBody) {
        academicResults.add(new AdmissionAcademicResult(this, subject, grade, examinationBody));
    }

    public AdmissionDocument addDocument(String name, boolean required) {
        AdmissionDocument document = new AdmissionDocument(this, name, required);
        documents.add(document);
        return document;
    }

    public void record(String message, String actorType, UUID actorId) {
        history.add(new AdmissionHistoryEntry(this, message, stage, actorType, actorId));
        updatedAt = Instant.now();
    }

    public void addDocumentEvent(String message, String actorType, UUID actorId) {
        history.add(new AdmissionHistoryEntry(this, message, stage, actorType, actorId));
        updatedAt = Instant.now();
    }

    public void changeStage(AdmissionStage stage) {
        this.stage = stage;
        this.updatedAt = Instant.now();
    }

    public void setClearance(boolean identityVerified, boolean feesCleared) {
        this.identityVerified = identityVerified;
        this.feesCleared = feesCleared;
        this.updatedAt = Instant.now();
    }

    public void issueOffer(AdmissionProgrammeChoice choice, LocalDate expiresOn) {
        this.offeredChoice = choice;
        this.offerExpiresOn = expiresOn;
        changeStage(AdmissionStage.OFFER_ISSUED);
    }

    public void setStudentId(UUID studentId) {
        this.studentId = studentId;
        this.updatedAt = Instant.now();
    }

    public boolean matchesApplicantToken(String tokenHash) {
        return applicantTokenHash.equals(tokenHash);
    }

    public String getReference() { return reference; }
    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getNationality() { return nationality; }
    public String getDistrict() { return district; }
    public String getLocation() { return location; }
    public String getKinFirstName() { return kinFirstName; }
    public String getKinMiddleName() { return kinMiddleName; }
    public String getKinLastName() { return kinLastName; }
    public String getKinRelationship() { return kinRelationship; }
    public String getKinPhone() { return kinPhone; }
    public String getKinEmail() { return kinEmail; }
    public String getPreviousInstitution() { return previousInstitution; }
    public String getQualification() { return qualification; }
    public int getCompletionYear() { return completionYear; }
    public String getIntake() { return intake; }
    public String getStudyMode() { return studyMode; }
    public AdmissionStage getStage() { return stage; }
    public boolean isIdentityVerified() { return identityVerified; }
    public boolean isFeesCleared() { return feesCleared; }
    public AdmissionProgrammeChoice getOfferedChoice() { return offeredChoice; }
    public LocalDate getOfferExpiresOn() { return offerExpiresOn; }
    public UUID getStudentId() { return studentId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getApplicantTokenHash() { return applicantTokenHash; }
    public List<AdmissionProgrammeChoice> getChoices() { return choices; }
    public List<AdmissionAcademicResult> getAcademicResults() { return academicResults; }
    public List<AdmissionDocument> getDocuments() { return documents; }
    public List<AdmissionHistoryEntry> getHistory() { return history; }
}
