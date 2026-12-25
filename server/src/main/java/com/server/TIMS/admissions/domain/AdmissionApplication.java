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

    @Column(name = "applicant_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicantAccountId;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "middle_name", length = 80)
    private String middleName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(name = "national_id", length = 80)
    private String nationalId;

    @Column(name = "passport_number", length = 80)
    private String passportNumber;

    @Column(name = "person_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID personId;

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

    @Column(name = "has_disability", nullable = false)
    private boolean hasDisability;

    @jakarta.persistence.Convert(converter = com.server.TIMS.security.PiiStringAttributeConverter.class)
    @Column(name = "disability_details", columnDefinition = "TEXT")
    private String disabilityDetails;

    @Column(name = "kin_first_name", nullable = false, length = 80)
    private String kinFirstName;

    @Column(name = "kin_middle_name", length = 80)
    private String kinMiddleName;

    @Column(name = "kin_last_name", nullable = false, length = 80)
    private String kinLastName;

    @Column(name = "kin_relationship", nullable = false, length = 40)
    private String kinRelationship;

    @jakarta.persistence.Convert(converter = com.server.TIMS.security.PiiStringAttributeConverter.class)
    @Column(name = "kin_phone", nullable = false, length = 512)
    private String kinPhone;

    @jakarta.persistence.Convert(converter = com.server.TIMS.security.PiiStringAttributeConverter.class)
    @Column(name = "kin_email", length = 512)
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
    private AdmissionStage stage = AdmissionStage.PENDING_PAYMENT;

    @Column(name = "application_fee_amount", nullable = false, precision = 14, scale = 2)
    private java.math.BigDecimal applicationFeeAmount = java.math.BigDecimal.ZERO;

    @Column(name = "application_fee_currency", nullable = false, length = 3)
    private String applicationFeeCurrency = "UGX";

    @Column(name = "identity_verified", nullable = false)
    private boolean identityVerified;

    @Column(name = "fees_cleared", nullable = false)
    private boolean feesCleared;

    @Column(name = "application_fee_verified", nullable = false)
    private boolean applicationFeeVerified;

    @Column(name = "duplicate_flagged", nullable = false)
    private boolean duplicateFlagged;

    @Column(name = "eligibility_score", precision = 8, scale = 2)
    private java.math.BigDecimal eligibilityScore;

    @Column(name = "eligibility_status", nullable = false, length = 30)
    private String eligibilityStatus = "NOT_EVALUATED";
    @Column(name = "admission_route", nullable = false, length = 40)
    private String admissionRoute = "UACE_DIRECT";
    @Column(name = "diploma_institution", length = 200)
    private String diplomaInstitution;
    @Column(name = "diploma_title", length = 200)
    private String diplomaTitle;
    @Column(name = "diploma_classification", length = 80)
    private String diplomaClassification;
    @Column(name = "diploma_completion_year")
    private Integer diplomaCompletionYear;
    @Column(name = "hec_institution", length = 200)
    private String hecInstitution;
    @Column(name = "hec_title", length = 200)
    private String hecTitle;
    @Column(name = "hec_classification", length = 80)
    private String hecClassification;
    @Column(name = "hec_completion_year")
    private Integer hecCompletionYear;
    @Column(name = "mature_exam_body", length = 120)
    private String matureExamBody;
    @Column(name = "mature_exam_year")
    private Integer matureExamYear;
    @Column(name = "mature_exam_score", precision = 8, scale = 2)
    private java.math.BigDecimal matureExamScore;
    @Column(name = "mature_pass_mark", precision = 8, scale = 2)
    private java.math.BigDecimal maturePassMark;
    @Column(name = "intl_country", length = 80)
    private String intlCountry;
    @Column(name = "intl_qualification_system", length = 120)
    private String intlQualificationSystem;
    @Column(name = "intl_qualification_name", length = 200)
    private String intlQualificationName;
    @Column(name = "intl_awarding_body", length = 200)
    private String intlAwardingBody;
    @Column(name = "intl_examination_year")
    private Integer intlExaminationYear;
    @Column(name = "degree_university", length = 200)
    private String degreeUniversity;
    @Column(name = "degree_title", length = 200)
    private String degreeTitle;
    @Column(name = "degree_field", length = 200)
    private String degreeField;
    @Column(name = "degree_graduation_year")
    private Integer degreeGraduationYear;
    @Column(name = "degree_classification", length = 80)
    private String degreeClassification;
    @Column(name = "special_scheme_category", length = 120)
    private String specialSchemeCategory;
    @Column(name = "masters_university", length = 200)
    private String mastersUniversity;
    @Column(name = "masters_degree_title", length = 200)
    private String mastersDegreeTitle;
    @Column(name = "masters_field", length = 200)
    private String mastersField;
    @Column(name = "masters_graduation_year")
    private Integer mastersGraduationYear;
    @Column(name = "masters_classification", length = 80)
    private String mastersClassification;
    @Column(name = "masters_cgpa", precision = 5, scale = 2)
    private java.math.BigDecimal mastersCgpa;
    @Column(name = "phd_previous_degree", length = 200)
    private String phdPreviousDegree;
    @Column(name = "phd_research_title", length = 300)
    private String phdResearchTitle;
    @Column(name = "phd_research_area", length = 200)
    private String phdResearchArea;
    @Column(name = "phd_concept_summary", length = 2000)
    private String phdConceptSummary;
    @Column(name = "uce_status", nullable = false, length = 20)
    private String uceStatus = "NOT_EVALUATED";
    @Column(name = "uace_status", nullable = false, length = 20)
    private String uaceStatus = "NOT_EVALUATED";
    @Column(name = "selection_status", nullable = false, length = 30)
    private String selectionStatus = "NOT_SELECTED";
    @Column(name = "programme_rank")
    private Integer programmeRank;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offered_choice_id")
    private AdmissionProgrammeChoice offeredChoice;

    @Column(name = "offer_expires_on")
    private LocalDate offerExpiresOn;

    @Column(name = "payment_deadline")
    private LocalDate paymentDeadline;

    @Column(name = "offer_conditional", nullable = false)
    private boolean offerConditional;

    @Column(name = "offer_conditions", length = 1000)
    private String offerConditions;

    @Column(name = "last_offer_reminder_on")
    private LocalDate lastOfferReminderOn;

    @Column(name = "admission_letter_verification_code", length = 64)
    private String admissionLetterVerificationCode;

    @Column(name = "student_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "applicant_profile_confirmed_at")
    private Instant applicantProfileConfirmedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionProgrammeChoice> choices = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionAcademicResult> academicResults = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionEducationRecord> educationRecords = new ArrayList<>();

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

    public void setIdentity(String nationalId, String passportNumber, UUID personId) {
        this.nationalId = nationalId;
        this.passportNumber = passportNumber;
        this.personId = personId;
    }

    public void assignApplicantAccountId(UUID applicantAccountId) {
        if (this.applicantAccountId != null && !this.applicantAccountId.equals(applicantAccountId)) {
            throw new IllegalStateException("An application cannot be linked to another applicant account");
        }
        this.applicantAccountId = java.util.Objects.requireNonNull(applicantAccountId);
        this.updatedAt = Instant.now();
    }

    public void setDisabilityInformation(boolean hasDisability, String disabilityDetails) {
        this.hasDisability = hasDisability;
        this.disabilityDetails = hasDisability ? disabilityDetails : null;
        this.updatedAt = Instant.now();
    }

    public void updateApplicantDetails(String firstName, String middleName, String lastName,
                                       String email, String phone, String gender,
                                       String nationality, String district, String location) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.gender = gender;
        this.nationality = nationality;
        this.district = district;
        this.location = location;
        this.updatedAt = Instant.now();
    }

    public void updateKinDetails(String kinFirstName, String kinMiddleName, String kinLastName,
                                 String kinRelationship, String kinPhone, String kinEmail) {
        this.kinFirstName = kinFirstName;
        this.kinMiddleName = kinMiddleName;
        this.kinLastName = kinLastName;
        this.kinRelationship = kinRelationship;
        this.kinPhone = kinPhone;
        this.kinEmail = kinEmail;
        this.updatedAt = Instant.now();
    }

    public void updateEducationDetails(String previousInstitution, String qualification, Integer completionYear,
                                       String intake, String studyMode) {
        this.previousInstitution = previousInstitution;
        this.qualification = qualification;
        if (completionYear != null) this.completionYear = completionYear;
        this.intake = intake;
        this.studyMode = studyMode;
        this.updatedAt = Instant.now();
    }

    public void verifyApplicationFee() {
        this.applicationFeeVerified = true;
        if (stage == AdmissionStage.PENDING_PAYMENT) {
            this.stage = AdmissionStage.SUBMITTED;
        }
        this.updatedAt = Instant.now();
    }

    public void setApplicationFee(java.math.BigDecimal amount, String currency) {
        if (amount == null || amount.signum() < 0 || currency == null || !currency.matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("Application fee amount and currency are invalid");
        }
        this.applicationFeeAmount = amount;
        this.applicationFeeCurrency = currency.toUpperCase(java.util.Locale.ROOT);
        this.updatedAt = Instant.now();
    }

    public void flagPossibleDuplicate() {
        duplicateFlagged = true;
        updatedAt = Instant.now();
    }

    public void clearDuplicateFlag() {
        duplicateFlagged = false;
        updatedAt = Instant.now();
    }

    public void setEligibility(java.math.BigDecimal score, String status) {
        this.eligibilityScore = score;
        this.eligibilityStatus = status;
        this.updatedAt = Instant.now();
    }

    public void issueOffer(AdmissionProgrammeChoice choice, LocalDate expiresOn, boolean conditional, String conditions) {
        this.offeredChoice = choice;
        this.offerExpiresOn = expiresOn;
        this.offerConditional = conditional;
        this.offerConditions = conditions;
        this.lastOfferReminderOn = null;
        changeStage(AdmissionStage.OFFER_ISSUED);
    }

    public void addChoice(Programme programme, int priority) {
        choices.add(new AdmissionProgrammeChoice(this, programme, priority));
    }

    public void addAcademicResult(String subject, String grade, String examinationBody) {
        academicResults.add(new AdmissionAcademicResult(this, subject, grade, examinationBody));
    }

    public AdmissionEducationRecord addEducationRecord(String level, String schoolName, String centreNumber,
                                                       String candidateNumber, int completionYear) {
        AdmissionEducationRecord record = new AdmissionEducationRecord(this, level, schoolName, centreNumber,
            candidateNumber, completionYear);
        educationRecords.add(record);
        return record;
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

    public void setPaymentDeadline(LocalDate deadline) {
        this.paymentDeadline = deadline;
        this.updatedAt = Instant.now();
    }

    public void issueOffer(AdmissionProgrammeChoice choice, LocalDate expiresOn) {
        issueOffer(choice, expiresOn, false, null);
    }

    public void convertConditionalOffer() {
        if (!offerConditional || stage != AdmissionStage.OFFER_ISSUED) {
            throw new IllegalStateException("Only an active conditional offer can be converted");
        }
        offerConditional = false;
        offerConditions = null;
        updatedAt = Instant.now();
    }

    public void recordOfferReminder(LocalDate reminderDate) {
        lastOfferReminderOn = reminderDate;
        updatedAt = Instant.now();
    }

    public void setAdmissionLetterVerificationCode(String verificationCode) {
        this.admissionLetterVerificationCode = verificationCode;
        this.updatedAt = Instant.now();
    }

    public void setStudentId(UUID studentId) {
        this.studentId = studentId;
        this.updatedAt = Instant.now();
    }

    public void confirmRegistrationProfile(String firstName, String middleName, String lastName,
                                           String phone, LocalDate dateOfBirth, String gender,
                                           String nationality, String district, String location,
                                           String kinFirstName, String kinMiddleName, String kinLastName,
                                           String kinRelationship, String kinPhone, String kinEmail) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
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
        this.applicantProfileConfirmedAt = Instant.now();
        this.updatedAt = this.applicantProfileConfirmedAt;
    }

    public boolean matchesApplicantToken(String tokenHash) {
        return applicantTokenHash.equals(tokenHash);
    }

    public String getReference() { return reference; }
    public UUID getApplicantAccountId() { return applicantAccountId; }
    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getNationalId() { return nationalId; }
    public String getPassportNumber() { return passportNumber; }
    public UUID getPersonId() { return personId; }
    public String getPhone() { return phone; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getNationality() { return nationality; }
    public String getDistrict() { return district; }
    public String getLocation() { return location; }
    public boolean hasDisability() { return hasDisability; }
    public String getDisabilityDetails() { return disabilityDetails; }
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
    public boolean isApplicationFeeVerified() { return applicationFeeVerified; }
    public java.math.BigDecimal getApplicationFeeAmount() { return applicationFeeAmount; }
    public String getApplicationFeeCurrency() { return applicationFeeCurrency; }
    public boolean isDuplicateFlagged() { return duplicateFlagged; }
    public java.math.BigDecimal getEligibilityScore() { return eligibilityScore; }
    public String getDiplomaInstitution() { return diplomaInstitution; }
    public void setDiplomaInstitution(String v) { this.diplomaInstitution = v; }
    public String getDiplomaTitle() { return diplomaTitle; }
    public void setDiplomaTitle(String v) { this.diplomaTitle = v; }
    public String getDiplomaClassification() { return diplomaClassification; }
    public void setDiplomaClassification(String v) { this.diplomaClassification = v; }
    public Integer getDiplomaCompletionYear() { return diplomaCompletionYear; }
    public void setDiplomaCompletionYear(Integer v) { this.diplomaCompletionYear = v; }
    public String getHecInstitution() { return hecInstitution; }
    public void setHecInstitution(String v) { this.hecInstitution = v; }
    public String getHecTitle() { return hecTitle; }
    public void setHecTitle(String v) { this.hecTitle = v; }
    public String getHecClassification() { return hecClassification; }
    public void setHecClassification(String v) { this.hecClassification = v; }
    public Integer getHecCompletionYear() { return hecCompletionYear; }
    public void setHecCompletionYear(Integer v) { this.hecCompletionYear = v; }
    public String getMatureExamBody() { return matureExamBody; }
    public void setMatureExamBody(String v) { this.matureExamBody = v; }
    public Integer getMatureExamYear() { return matureExamYear; }
    public void setMatureExamYear(Integer v) { this.matureExamYear = v; }
    public java.math.BigDecimal getMatureExamScore() { return matureExamScore; }
    public void setMatureExamScore(java.math.BigDecimal v) { this.matureExamScore = v; }
    public java.math.BigDecimal getMaturePassMark() { return maturePassMark; }
    public void setMaturePassMark(java.math.BigDecimal v) { this.maturePassMark = v; }
    public String getIntlCountry() { return intlCountry; }
    public void setIntlCountry(String v) { this.intlCountry = v; }
    public String getIntlQualificationSystem() { return intlQualificationSystem; }
    public void setIntlQualificationSystem(String v) { this.intlQualificationSystem = v; }
    public String getIntlQualificationName() { return intlQualificationName; }
    public void setIntlQualificationName(String v) { this.intlQualificationName = v; }
    public String getIntlAwardingBody() { return intlAwardingBody; }
    public void setIntlAwardingBody(String v) { this.intlAwardingBody = v; }
    public Integer getIntlExaminationYear() { return intlExaminationYear; }
    public void setIntlExaminationYear(Integer v) { this.intlExaminationYear = v; }
    public String getDegreeUniversity() { return degreeUniversity; }
    public void setDegreeUniversity(String v) { this.degreeUniversity = v; }
    public String getDegreeTitle() { return degreeTitle; }
    public void setDegreeTitle(String v) { this.degreeTitle = v; }
    public String getDegreeField() { return degreeField; }
    public void setDegreeField(String v) { this.degreeField = v; }
    public Integer getDegreeGraduationYear() { return degreeGraduationYear; }
    public void setDegreeGraduationYear(Integer v) { this.degreeGraduationYear = v; }
    public String getDegreeClassification() { return degreeClassification; }
    public void setDegreeClassification(String v) { this.degreeClassification = v; }
    public String getSpecialSchemeCategory() { return specialSchemeCategory; }
    public void setSpecialSchemeCategory(String v) { this.specialSchemeCategory = v; }
    public String getMastersUniversity() { return mastersUniversity; }
    public void setMastersUniversity(String v) { this.mastersUniversity = v; }
    public String getMastersDegreeTitle() { return mastersDegreeTitle; }
    public void setMastersDegreeTitle(String v) { this.mastersDegreeTitle = v; }
    public String getMastersField() { return mastersField; }
    public void setMastersField(String v) { this.mastersField = v; }
    public Integer getMastersGraduationYear() { return mastersGraduationYear; }
    public void setMastersGraduationYear(Integer v) { this.mastersGraduationYear = v; }
    public String getMastersClassification() { return mastersClassification; }
    public void setMastersClassification(String v) { this.mastersClassification = v; }
    public java.math.BigDecimal getMastersCgpa() { return mastersCgpa; }
    public void setMastersCgpa(java.math.BigDecimal v) { this.mastersCgpa = v; }
    public String getPhdPreviousDegree() { return phdPreviousDegree; }
    public void setPhdPreviousDegree(String v) { this.phdPreviousDegree = v; }
    public String getPhdResearchTitle() { return phdResearchTitle; }
    public void setPhdResearchTitle(String v) { this.phdResearchTitle = v; }
    public String getPhdResearchArea() { return phdResearchArea; }
    public void setPhdResearchArea(String v) { this.phdResearchArea = v; }
    public String getPhdConceptSummary() { return phdConceptSummary; }
    public void setPhdConceptSummary(String v) { this.phdConceptSummary = v; }
    public String getEligibilityStatus() { return eligibilityStatus; }
    public String getAdmissionRoute() { return admissionRoute; }
    public void setAdmissionRoute(String admissionRoute) { this.admissionRoute = admissionRoute == null || admissionRoute.isBlank() ? "UACE_DIRECT" : admissionRoute; }
    public String getUceStatus() { return uceStatus; }
    public void setUceStatus(String uceStatus) { this.uceStatus = uceStatus == null ? "NOT_EVALUATED" : uceStatus; }
    public String getUaceStatus() { return uaceStatus; }
    public void setUaceStatus(String uaceStatus) { this.uaceStatus = uaceStatus == null ? "NOT_EVALUATED" : uaceStatus; }
    public String getSelectionStatus() { return selectionStatus; }
    public void setSelectionStatus(String selectionStatus) { this.selectionStatus = selectionStatus == null ? "NOT_SELECTED" : selectionStatus; }
    public Integer getProgrammeRank() { return programmeRank; }
    public void setProgrammeRank(Integer programmeRank) { this.programmeRank = programmeRank; }
    public AdmissionProgrammeChoice getOfferedChoice() { return offeredChoice; }
    public LocalDate getOfferExpiresOn() { return offerExpiresOn; }
    public LocalDate getPaymentDeadline() { return paymentDeadline; }
    public boolean isOfferConditional() { return offerConditional; }
    public String getOfferConditions() { return offerConditions; }
    public LocalDate getLastOfferReminderOn() { return lastOfferReminderOn; }
    public String getAdmissionLetterVerificationCode() { return admissionLetterVerificationCode; }
    public UUID getStudentId() { return studentId; }
    @Column(name = "campus_id", length = 36)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private UUID campusId;
    public UUID getCampusId() { return campusId; }
    public void assignCampus(UUID campusId) { this.campusId = campusId; }
    public Instant getApplicantProfileConfirmedAt() { return applicantProfileConfirmedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getApplicantTokenHash() { return applicantTokenHash; }
    public List<AdmissionProgrammeChoice> getChoices() { return choices; }
    public List<AdmissionAcademicResult> getAcademicResults() { return academicResults; }
    public List<AdmissionEducationRecord> getEducationRecords() { return educationRecords; }
    public List<AdmissionDocument> getDocuments() { return documents; }
    public List<AdmissionHistoryEntry> getHistory() { return history; }
}
