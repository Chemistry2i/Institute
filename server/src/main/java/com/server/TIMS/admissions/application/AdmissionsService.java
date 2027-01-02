package com.server.TIMS.admissions.application;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.common.application.SearchDatabaseSupport;
import com.server.TIMS.admissions.api.AdmissionsDtos;
import com.server.TIMS.admissions.applicant.application.ApplicantAccountService;
import com.server.TIMS.admissions.domain.AdmissionAcademicResult;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionEducationRecord;
import com.server.TIMS.admissions.domain.AdmissionEligibilityCriteria;
import com.server.TIMS.admissions.domain.AdmissionFeePayment;
import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionHistoryEntry;
import com.server.TIMS.admissions.domain.AdmissionIntake;
import com.server.TIMS.admissions.domain.AdmissionIntakeCapacity;
import com.server.TIMS.admissions.domain.AdmissionProgrammeChoice;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.domain.ApplicationAppeal;
import com.server.TIMS.admissions.domain.ApplicationDeferment;
import com.server.TIMS.admissions.domain.ApplicationEvaluation;
import com.server.TIMS.admissions.domain.HigherDegreesReview;
import com.server.TIMS.admissions.domain.ResearchProposal;
import com.server.TIMS.admissions.domain.StaffStudyApplication;
import com.server.TIMS.admissions.domain.SupervisorAssignment;
import com.server.TIMS.admissions.domain.SupervisorProfile;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.admissions.repository.AdmissionDocumentRepository;
import com.server.TIMS.admissions.repository.AdmissionEligibilityCriteriaRepository;
import com.server.TIMS.admissions.repository.AdmissionFeePaymentRepository;
import com.server.TIMS.admissions.repository.AdmissionIntakeRepository;
import com.server.TIMS.admissions.repository.ApplicationAppealRepository;
import com.server.TIMS.admissions.repository.ApplicationDefermentRepository;
import com.server.TIMS.admissions.repository.ApplicationEvaluationRepository;
import com.server.TIMS.admissions.repository.HigherDegreesReviewRepository;
import com.server.TIMS.admissions.repository.ResearchProposalRepository;
import com.server.TIMS.admissions.repository.StaffStudyApplicationRepository;
import com.server.TIMS.admissions.repository.SupervisorAssignmentRepository;
import com.server.TIMS.admissions.repository.SupervisorProfileRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.documents.application.QrCodeRenderingService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.domain.Campus;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.student.application.StudentNumberGenerator;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.PersonIdentity;
import com.server.TIMS.student.repository.PersonIdentityRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.application.PersonIdentityLinkService;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import com.server.TIMS.lifecycle.domain.EnrolmentVerification;
import com.server.TIMS.lifecycle.repository.EnrolmentVerificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.domain.NotificationChannel;
import com.server.TIMS.documents.application.DocumentGenerationService;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class AdmissionsService {
    private com.server.TIMS.finance.application.FinanceService financeService;
    private AcademicPeriodRepository academicPeriods;
    private EnrolmentVerificationRepository enrolmentVerifications;
    private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
    private SearchDatabaseSupport searchDatabaseSupport;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setFinanceService(com.server.TIMS.finance.application.FinanceService financeService) {
        this.financeService = financeService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setScopeService(com.server.TIMS.governance.application.OrganisationalScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setSearchDatabaseSupport(SearchDatabaseSupport searchDatabaseSupport) {
        this.searchDatabaseSupport = searchDatabaseSupport;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setCentralRegistrationDependencies(AcademicPeriodRepository academicPeriods,
                                                   EnrolmentVerificationRepository enrolmentVerifications) {
        this.academicPeriods = academicPeriods;
        this.enrolmentVerifications = enrolmentVerifications;
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<String> REQUIRED_DOCUMENTS = List.of("Identity document", "Academic certificate", "Academic transcript");
    private final AdmissionApplicationRepository applications;
    private final AdmissionDocumentRepository documents;
    private final AdmissionIntakeRepository intakes;
    private final ProgrammeRepository programmes;
    private final StudentRepository students;
    private final StudentStatusHistoryRepository studentStatusHistory;
    private final UserAccountRepository users;
    private final DocumentStorageService documentStorage;
    private final AuditService auditService;
    private final AdmissionEligibilityCriteriaRepository eligibilityCriteria;
    private final AdmissionFeePaymentRepository feePayments;
    private final PersonIdentityRepository people;
    private final DocumentGenerationService documentGeneration;
    private final NotificationService notifications;
    private final DocumentTemplateRepository documentTemplates;
    private InstitutionRepository institutions;
    private CampusRepository campuses;
    private PersonIdentityLinkService personIdentityLinks;
    private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;
    private com.server.TIMS.governance.repository.ApprovalInstanceRepository approvalInstances;
    private QrCodeRenderingService qrCodeRendering;
    private ApplicantAccountService applicantAccountService;
    private TransactionTemplate requiresNewTemplate;
    private ApplicationEvaluationRepository applicationEvaluations;
    private ResearchProposalRepository researchProposals;
    private SupervisorProfileRepository supervisorProfiles;
    private SupervisorAssignmentRepository supervisorAssignments;
    private HigherDegreesReviewRepository higherDegreesReviews;
    private ApplicationAppealRepository applicationAppeals;
    private ApplicationDefermentRepository applicationDeferments;
    private StaffStudyApplicationRepository staffStudyApplications;
    private StudentNumberGenerator studentNumberGenerator;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setWorkflowExtensionRepositories(
            ApplicationEvaluationRepository applicationEvaluations,
            ResearchProposalRepository researchProposals,
            SupervisorProfileRepository supervisorProfiles,
            SupervisorAssignmentRepository supervisorAssignments,
            HigherDegreesReviewRepository higherDegreesReviews,
            ApplicationAppealRepository applicationAppeals,
            ApplicationDefermentRepository applicationDeferments,
            StaffStudyApplicationRepository staffStudyApplications) {
        this.applicationEvaluations = applicationEvaluations;
        this.researchProposals = researchProposals;
        this.supervisorProfiles = supervisorProfiles;
        this.supervisorAssignments = supervisorAssignments;
        this.higherDegreesReviews = higherDegreesReviews;
        this.applicationAppeals = applicationAppeals;
        this.applicationDeferments = applicationDeferments;
        this.staffStudyApplications = staffStudyApplications;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setStudentNumberGenerator(StudentNumberGenerator studentNumberGenerator) {
        this.studentNumberGenerator = studentNumberGenerator;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public AdmissionsService(AdmissionApplicationRepository applications, AdmissionDocumentRepository documents,
                             AdmissionIntakeRepository intakes, ProgrammeRepository programmes, StudentRepository students,
                             StudentStatusHistoryRepository studentStatusHistory, UserAccountRepository users,
                             DocumentStorageService documentStorage, AuditService auditService,
                             AdmissionEligibilityCriteriaRepository eligibilityCriteria,
                             AdmissionFeePaymentRepository feePayments, PersonIdentityRepository people,
                             DocumentGenerationService documentGeneration, NotificationService notifications,
                             DocumentTemplateRepository documentTemplates,
                             com.server.TIMS.governance.repository.ApprovalInstanceRepository approvalInstances) {
        this.applications = applications;
        this.documents = documents;
        this.intakes = intakes;
        this.programmes = programmes;
        this.students = students;
        this.studentStatusHistory = studentStatusHistory;
        this.users = users;
        this.documentStorage = documentStorage;
        this.auditService = auditService;
        this.eligibilityCriteria = eligibilityCriteria;
        this.feePayments = feePayments;
        this.people = people;
        this.documentGeneration = documentGeneration;
        this.notifications = notifications;
        this.documentTemplates = documentTemplates;
        this.approvalInstances = approvalInstances;
    }

    public AdmissionsService(AdmissionApplicationRepository applications, AdmissionDocumentRepository documents,
                             AdmissionIntakeRepository intakes, ProgrammeRepository programmes, StudentRepository students,
                             StudentStatusHistoryRepository studentStatusHistory, UserAccountRepository users,
                             DocumentStorageService documentStorage, AuditService auditService) {
        this(applications, documents, intakes, programmes, students, studentStatusHistory, users,
            documentStorage, auditService, null, null, null, null, null, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setApprovalEngine(com.server.TIMS.governance.application.ApprovalEngineService approvalEngine) {
        this.approvalEngine = approvalEngine;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPersonIdentityLinks(PersonIdentityLinkService personIdentityLinks) {
        this.personIdentityLinks = personIdentityLinks;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setQrCodeRendering(QrCodeRenderingService qrCodeRendering) {
        this.qrCodeRendering = qrCodeRendering;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setInstitutionRepository(InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCampusRepository(CampusRepository campuses) {
        this.campuses = campuses;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setApplicantAccountService(ApplicantAccountService applicantAccountService) {
        this.applicantAccountService = applicantAccountService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setPlatformTransactionManager(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.requiresNewTemplate = template;
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ProgrammeOption> publicProgrammes() {
        return programmes.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream().filter(Programme::isActive)
            .map(programme -> new AdmissionsDtos.ProgrammeOption(programme.getId(), programme.getCode(),
                programme.getName(), programme.getFaculty(), programme.getDurationYears()))
            .toList();
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.PublicInstitutionProfile publicInstitutionProfile() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution inst = institutions == null ? null : institutions.findById(institutionId).orElse(null);
        List<AdmissionsDtos.PublicCampusOption> campusList = campuses == null ? List.of()
            : campuses.findAllByInstitutionId(institutionId).stream()
                .filter(Campus::isActive)
                .map(c -> new AdmissionsDtos.PublicCampusOption(c.getId(), c.getCode(), c.getName(), c.getLocation()))
                .toList();
        return new AdmissionsDtos.PublicInstitutionProfile(
            inst != null ? inst.getName() : "TIMS Institution",
            inst != null ? inst.getShortName() : null,
            inst != null ? inst.getCode() : "TIMS",
            inst != null ? inst.getEmail() : null,
            inst != null ? inst.getPhone() : null,
            inst != null ? inst.getAddress() : null,
            inst != null ? inst.getLocation() : null,
            inst != null ? inst.getCurrency() : "UGX",
            inst != null ? inst.getLogoDataUrl() : null,
            campusList
        );
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.IntakeResponse> publicIntakes() {
        UUID institutionId = TenantContext.requireInstitutionId();
        LocalDate today = localToday(institutionId);
        return intakes.findByInstitutionIdAndActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(
            institutionId, today, today)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationCreatedResponse submit(AdmissionsDtos.ApplicationSubmissionRequest request) {
        return submit(request, null);
    }

    @Transactional
    public AdmissionsDtos.ApplicationCreatedResponse submit(
            AdmissionsDtos.ApplicationSubmissionRequest request, UUID applicantAccountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LocalDate today = localToday(institutionId);
        boolean hasDisability = Boolean.TRUE.equals(request.hasDisability());
        String disabilityDetails = trimToNull(request.disabilityDetails());
        if (hasDisability && disabilityDetails == null) {
            throw new IllegalArgumentException("Describe the disability or accessibility support you may need");
        }
        if (!hasDisability && disabilityDetails != null) {
            throw new IllegalArgumentException("Disability details can only be provided when the answer is yes");
        }
        if (!request.dateOfBirth().isBefore(today)) {
            throw new IllegalArgumentException("Date of birth must be in the past");
        }
        boolean intakeOpen = intakes.findByInstitutionIdAndActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(institutionId, today, today)
            .stream().anyMatch(intake -> intake.getName().equals(request.intake()));
        if (!intakeOpen) throw new IllegalArgumentException("The selected admissions intake is not open");
        AdmissionIntake selectedIntake = intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, request.intake().trim())
            .orElseThrow(() -> new IllegalArgumentException("The selected admissions intake is not open"));
        if (request.programmeChoices().stream().distinct().count() != request.programmeChoices().size()) {
            throw new IllegalArgumentException("Programme choices must be unique");
        }
        List<AdmissionsDtos.EducationRecordRequest> educationRecords = request.educationRecords() == null
            ? List.of() : request.educationRecords();
        List<AdmissionsDtos.ResultRequest> legacyResults = request.academicResults() == null
            ? List.of() : request.academicResults();
        if (educationRecords.isEmpty() && legacyResults.isEmpty()) {
            throw new IllegalArgumentException("Add at least one examination result");
        }
        if (educationRecords.stream().map(AdmissionsDtos.EducationRecordRequest::level).distinct().count()
                != educationRecords.size()) {
            throw new IllegalArgumentException("Only one education record per examination level is allowed");
        }
        if (educationRecords.stream().anyMatch(record -> !List.of("UCE", "UACE").contains(record.level()))) {
            throw new IllegalArgumentException("Education level must be UCE or UACE");
        }
        List<Programme> choices = request.programmeChoices().stream().map(id -> programmes.findByIdAndInstitutionId(id, institutionId)
            .filter(Programme::isActive).orElseThrow(() -> new IllegalArgumentException("A selected programme is not available"))).toList();
        String normalizedEmail = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        String normalizedPhone = normalizePhone(request.phone());
        String nationalId = trimToNull(request.nationalId());
        String passportNumber = trimToNull(request.passportNumber());
        List<AdmissionApplication> duplicates = applications.findDuplicateApplicants(
            institutionId, normalizedEmail, normalizedPhone, nationalId, passportNumber);
        if (!duplicates.isEmpty()) {
            throw new IllegalArgumentException("An application with matching email, phone, national ID, or passport already exists");
        }

        String accessToken = createToken();
        PersonIdentity person = new PersonIdentity(request.firstName().trim(), trimToNull(request.middleName()),
            request.lastName().trim(), normalizedEmail);
        person.assignInstitutionId(institutionId);
        UUID personId = people.save(person).getPersonId();
        AdmissionApplication application = new AdmissionApplication(
            createReference(), hashToken(accessToken), request.firstName().trim(), trimToNull(request.middleName()),
            request.lastName().trim(), normalizedEmail, normalizedPhone, request.dateOfBirth(),
            request.gender().trim(), request.nationality().trim(), trimToNull(request.district()), request.location().trim(),
            request.kinFirstName().trim(), trimToNull(request.kinMiddleName()), request.kinLastName().trim(),
            request.kinRelationship().trim(), request.kinPhone().trim(), trimToNull(request.kinEmail()),
            request.previousInstitution().trim(), request.qualification().trim(), request.completionYear(),
            request.intake().trim(), request.studyMode().trim()
        );
        application.setDisabilityInformation(hasDisability, disabilityDetails);
        application.setAdmissionRoute(request.admissionRoute());
        application.setDiplomaInstitution(trimToNull(request.diplomaInstitution()));
        application.setDiplomaTitle(trimToNull(request.diplomaTitle()));
        application.setDiplomaClassification(trimToNull(request.diplomaClassification()));
        application.setDiplomaCompletionYear(request.diplomaCompletionYear());
        application.setMatureExamBody(trimToNull(request.matureExamBody()));
        application.setMatureExamYear(request.matureExamYear());
        application.setMatureExamScore(request.matureExamScore());
        application.setMaturePassMark(request.maturePassMark());
        application.setIntlCountry(trimToNull(request.intlCountry()));
        application.setIntlQualificationSystem(trimToNull(request.intlQualificationSystem()));
        application.setIntlQualificationName(trimToNull(request.intlQualificationName()));
        application.setIntlAwardingBody(trimToNull(request.intlAwardingBody()));
        application.setIntlExaminationYear(request.intlExaminationYear());
        application.setDegreeUniversity(trimToNull(request.degreeUniversity()));
        application.setDegreeTitle(trimToNull(request.degreeTitle()));
        application.setDegreeField(trimToNull(request.degreeField()));
        application.setDegreeGraduationYear(request.degreeGraduationYear());
        application.setDegreeClassification(trimToNull(request.degreeClassification()));
        application.setSpecialSchemeCategory(trimToNull(request.specialSchemeCategory()));
        application.setMastersUniversity(trimToNull(request.mastersUniversity()));
        application.setMastersDegreeTitle(trimToNull(request.mastersDegreeTitle()));
        application.setMastersField(trimToNull(request.mastersField()));
        application.setMastersGraduationYear(request.mastersGraduationYear());
        application.setMastersClassification(trimToNull(request.mastersClassification()));
        application.setMastersCgpa(request.mastersCgpa());
        application.setPhdPreviousDegree(trimToNull(request.phdPreviousDegree()));
        application.setPhdResearchTitle(trimToNull(request.phdResearchTitle()));
        application.setPhdResearchArea(trimToNull(request.phdResearchArea()));
        application.setPhdConceptSummary(trimToNull(request.phdConceptSummary()));
        application.setIdentity(nationalId, passportNumber, personId);
        if (applicantAccountId != null) application.assignApplicantAccountId(applicantAccountId);
        String feeCurrency = (institutions != null ? institutions.findById(institutionId) : java.util.Optional.<com.server.TIMS.institution.domain.Institution>empty())
            .map(com.server.TIMS.institution.domain.Institution::getCurrency)
            .filter(c -> c != null && !c.isBlank())
            .map(c -> c.trim().toUpperCase(java.util.Locale.ROOT))
            .orElse("UGX");
        application.setApplicationFee(selectedIntake.getApplicationFeeAmount(), feeCurrency);
        if (selectedIntake.getApplicationFeeAmount().signum() > 0) {
            application.setPaymentDeadline(localToday(institutionId).plusDays(14));
        }
        if (selectedIntake.getApplicationFeeAmount().signum() == 0) application.verifyApplicationFee();
        application.assignInstitutionId(institutionId);
        for (int index = 0; index < choices.size(); index++) application.addChoice(choices.get(index), index + 1);
        for (AdmissionsDtos.EducationRecordRequest recordRequest : educationRecords) {
            AdmissionEducationRecord educationRecord = application.addEducationRecord(recordRequest.level(),
                recordRequest.schoolName().trim(), recordRequest.centreNumber().trim(),
                recordRequest.candidateNumber().trim(), recordRequest.completionYear());
            recordRequest.academicResults().forEach(result -> educationRecord.addAcademicResult(
                result.subject().trim(), result.grade().trim(), "UNEB"));
        }
        legacyResults.forEach(result -> application.addAcademicResult(
            result.subject().trim(), result.grade().trim(), result.examinationBody().trim()));
        evaluateEligibility(application, institutionId);
        REQUIRED_DOCUMENTS.forEach(name -> application.addDocument(name, true));
        application.addDocument("Passport photo", false);
        application.record(application.isApplicationFeeVerified()
            ? "Application submitted (no application fee due)"
            : "Application saved; awaiting application fee payment", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "SUBMIT", "ADMISSION_APPLICATION", application.getId().toString(), "Applicant submitted an application");
        String confirmationSubject = application.isApplicationFeeVerified()
            ? "Application received" : "Application fee payment required";
        String confirmationBody = "Hello " + request.firstName().trim() + ", we received your application. "
            + "Your application reference is " + application.getReference() + ". "
            + (application.isApplicationFeeVerified() ? "Your application is submitted."
                : "Please sign in to the applicant portal to pay the " + application.getApplicationFeeCurrency()
                    + " " + application.getApplicationFeeAmount() + " application fee.");
        notifications.queueAdmissionSubmissionAcknowledgement(institutionId, normalizedEmail, normalizedPhone,
            confirmationSubject, confirmationBody);
        return new AdmissionsDtos.ApplicationCreatedResponse(application.getReference(), accessToken);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationResponse> applicantApplications(UUID applicantAccountId) {
        return applications.findAllByInstitutionIdAndApplicantAccountIdOrderByCreatedAtDesc(
                TenantContext.requireInstitutionId(), applicantAccountId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse claimApplicantApplication(
            String reference, String legacyToken, UUID applicantAccountId, String verifiedEmail, String verifiedPhone) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findForUpdateByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        if (legacyToken != null && !legacyToken.isBlank()) {
            verifyLegacyApplicantToken(application, legacyToken);
        }
        if (!application.getEmail().equalsIgnoreCase(verifiedEmail)
            || !normalizePhone(application.getPhone()).equals(normalizePhone(verifiedPhone))) {
            throw new IllegalArgumentException("The verified account email and phone must match the application");
        }
        application.assignApplicantAccountId(applicantAccountId);
        application.record("Legacy application linked to verified applicant account", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "CLAIM", "ADMISSION_APPLICATION", application.getId().toString(),
            "Legacy application linked to applicant account");
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.ApplicationResponse applicantApplication(String reference, String token) {
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        if (token != null && !token.isBlank()) {
            verifyApplicantToken(application, token);
        }
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.ApplicantCentralRegistrationStatusResponse applicantCentralRegistrationStatus(
            String reference, String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (application.getStudentId() == null) {
            return new AdmissionsDtos.ApplicantCentralRegistrationStatusResponse("NOT_STARTED", null);
        }
        if (enrolmentVerifications == null) {
            throw new IllegalStateException("Central registration status is unavailable");
        }
        EnrolmentVerification verification = enrolmentVerifications
            .findByInstitutionIdAndStudentId(institutionId, application.getStudentId())
            .filter(candidate -> application.getId().equals(candidate.getAdmissionApplicationId()))
            .orElseThrow(() -> new IllegalStateException("Central registration status could not be found"));
        return new AdmissionsDtos.ApplicantCentralRegistrationStatusResponse(
            verification.getStatus(),
            "REJECTED".equals(verification.getStatus()) ? verification.getNotes() : null);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse confirmApplicantRegistrationProfile(
            String reference, String token, AdmissionsDtos.ApplicantRegistrationProfileRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findForUpdateByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (application.getStage() != AdmissionStage.ACCEPTED) {
            throw new IllegalArgumentException("Registration details can only be confirmed after accepting an offer");
        }
        application.confirmRegistrationProfile(
            request.firstName().trim(), trimToNull(request.middleName()), request.lastName().trim(),
            request.phone().trim(), request.dateOfBirth(), request.gender().trim(), request.nationality().trim(),
            trimToNull(request.district()), request.location().trim(), request.kinFirstName().trim(),
            trimToNull(request.kinMiddleName()), request.kinLastName().trim(),
            request.kinRelationship().trim(), request.kinPhone().trim(), trimToNull(request.kinEmail()));
        application.record("Applicant reviewed and confirmed central-registration details", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "CONFIRM_REGISTRATION_PROFILE", "ADMISSION_APPLICATION",
            application.getId().toString(), "Applicant confirmed central-registration details");
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse lockApplicantApplicationForPayment(String reference, String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        AdmissionApplication locked = applications.findForUpdateByIdAndInstitutionId(application.getId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        return toResponse(locked);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse lockApplicationForPayment(UUID applicationId) {
        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(
            applicationId, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse recordApplicantFormDownload(String reference, String token) {
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        application.record("Application form PDF generated", "APPLICANT", null);
        applications.save(application);
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.DocumentResponse uploadApplicantDocument(UUID documentId, String token, MultipartFile upload) {
        AdmissionDocument document = documents.findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        AdmissionApplication application = documentApplication(document);
        verifyApplicantToken(application, token);
        if (isAdmissionLetterDocument(document)) {
            throw new IllegalArgumentException("The provisional admission letter is generated by Admissions and cannot be replaced");
        }
        if (!List.of(AdmissionStage.PENDING_PAYMENT, AdmissionStage.SUBMITTED, AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW,
            AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.APPROVED).contains(application.getStage())) {
            throw new IllegalArgumentException("Documents cannot be uploaded at this application stage");
        }
        if (upload == null || upload.isEmpty() || upload.getSize() > 10_000_000L) {
            throw new IllegalArgumentException("Documents must be non-empty and no larger than 10 MB");
        }
        String declaredContentType = upload.getContentType();
        if (declaredContentType != null && !declaredContentType.isBlank()
            && !java.util.List.of("application/pdf", "image/jpeg", "image/jpg", "image/png", "application/octet-stream")
                .contains(declaredContentType.toLowerCase(java.util.Locale.ROOT))) {
            throw new IllegalArgumentException("Only PDF, JPG, and PNG documents are allowed");
        }
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        String previousKey = document.getStorageKey();
        String previousPublicId = document.getCloudinaryPublicId();
        String previousResourceType = document.getCloudinaryResourceType();
        document.attach(stored.fileName(), stored.key(), stored.secureUrl(), stored.publicId(),
            stored.resourceType(), stored.format(), stored.version(), stored.contentType(), stored.size());
        if (previousKey != null) documentStorage.delete(previousKey, previousPublicId, previousResourceType);
        if (document.isRequired()
            && List.of(AdmissionStage.SUBMITTED, AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW)
                .contains(application.getStage())) {
            application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        }
        application.addDocumentEvent("Applicant uploaded " + document.getName(), "APPLICANT", null);
        refreshAdmissionLetterForDocumentChange(application, document);
        applications.save(application);
        auditService.record(null, "APPLICANT_DOCUMENT_UPLOAD", "ADMISSION_APPLICATION",
            application.getId().toString(), document.getName());
        return toDocumentResponse(document);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse uploadStaffDocument(UUID applicationId, UUID documentId,
                                                                  MultipartFile upload, String actorEmail) {
        AdmissionApplication application = findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        if (isAdmissionLetterDocument(document)) {
            throw new IllegalArgumentException("The provisional admission letter is generated by Admissions and cannot be replaced");
        }
        if (upload == null || upload.isEmpty() || upload.getSize() > 10_000_000L) {
            throw new IllegalArgumentException("Documents must be non-empty and no larger than 10 MB");
        }
        String declaredContentType = upload.getContentType();
        if (declaredContentType != null && !declaredContentType.isBlank()
            && !java.util.List.of("application/pdf", "image/jpeg", "image/jpg", "image/png", "application/octet-stream")
                .contains(declaredContentType.toLowerCase(java.util.Locale.ROOT))) {
            throw new IllegalArgumentException("Only PDF, JPG, and PNG documents are allowed");
        }
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        String previousKey = document.getStorageKey();
        String previousPublicId = document.getCloudinaryPublicId();
        String previousResourceType = document.getCloudinaryResourceType();
        document.attach(stored.fileName(), stored.key(), stored.secureUrl(), stored.publicId(),
            stored.resourceType(), stored.format(), stored.version(), stored.contentType(), stored.size());
        if (previousKey != null) documentStorage.delete(previousKey, previousPublicId, previousResourceType);
        if (document.isRequired() && application.getOfferedChoice() == null
            && application.getStage() != AdmissionStage.PENDING_PAYMENT
            && application.getStage() != AdmissionStage.DOCUMENTS_PENDING) {
            application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        }
        application.addDocumentEvent("Admissions staff uploaded " + document.getName(), "STAFF", actorId(actorEmail));
        refreshAdmissionLetterForDocumentChange(application, document);
        applications.save(application);
        auditService.record(actorId(actorEmail), "DOCUMENT_UPLOAD", "ADMISSION_APPLICATION", applicationId.toString(), document.getName());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse applicantOfferResponse(AdmissionsDtos.OfferResponseRequest request, String token) {
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(request.reference(), TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (application.getStage() != AdmissionStage.OFFER_ISSUED) throw new IllegalArgumentException("There is no active offer to respond to");
        if (request.accepted() && application.getOfferedChoice() == null) {
            throw new IllegalArgumentException("No offered programme is attached to this application");
        }
        if (application.getOfferExpiresOn() != null && application.getOfferExpiresOn().isBefore(localToday(TenantContext.requireInstitutionId()))) {
            throw new IllegalArgumentException("The offer response deadline has passed");
        }
        AdmissionStage next = request.accepted() ? AdmissionStage.ACCEPTED : AdmissionStage.DECLINED;
        application.changeStage(next);
        if (request.accepted()) attachAdmissionLetter(application);
        application.record("Applicant " + (request.accepted() ? "accepted" : "declined") + " the offer", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "OFFER_RESPONSE", "ADMISSION_APPLICATION", application.getId().toString(), next.name());
        queueApplicantEmailSafely(
            TenantContext.requireInstitutionId(),
            application,
            request.accepted()
                ? "Provisional admission accepted — " + application.getReference()
                : "Offer declined — " + application.getReference(),
            request.accepted()
                ? provisionalAdmissionEmailBody(application, true)
                : "Your decision to decline the admission offer for reference " + application.getReference()
                    + " has been recorded. If this was made in error, please contact Admissions.");
        if (!request.accepted()) promoteWaitlisted(application.getOfferedChoice() == null ? null
            : application.getOfferedChoice().getProgramme().getId(), application.getIntake());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse applicantWithdraw(String reference, String token, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (application.getStage() == AdmissionStage.ENROLLED
            || application.getStage() == AdmissionStage.OFFER_ISSUED
            || application.getStage() == AdmissionStage.ACCEPTED
            || application.getStage() == AdmissionStage.WITHDRAWN
            || application.getStage() == AdmissionStage.REJECTED
            || application.getStage() == AdmissionStage.DECLINED
            || application.getStage() == AdmissionStage.EXPIRED) {
            throw new IllegalArgumentException("This application can no longer be withdrawn at stage " + application.getStage());
        }
        String note = reason == null || reason.isBlank()
            ? "Application withdrawn by applicant"
            : "Application withdrawn by applicant: " + reason.trim();
        application.changeStage(AdmissionStage.WITHDRAWN);
        application.record(note, "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "APPLICANT_WITHDRAW", "ADMISSION_APPLICATION", application.getId().toString(), note);
        queueApplicantEmailSafely(institutionId, application,
            "Application withdrawn — " + application.getReference(),
            "Your application " + application.getReference() + " for " + application.getIntake()
                + " has been withdrawn as requested. Note: " + note);
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationEvaluationResponse> applicantEvaluations(String reference, String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (applicationEvaluations == null) return List.of();
        return applicationEvaluations.findAllByInstitutionIdAndApplicationIdOrderByEvaluatedAtDesc(institutionId, application.getId()).stream()
            .map(e -> {
                String progName = application.getChoices().stream()
                    .filter(c -> c.getId().equals(e.getProgrammeChoiceId()))
                    .map(c -> c.getProgramme().getName())
                    .findFirst().orElse("Programme");
                return new AdmissionsDtos.ApplicationEvaluationResponse(e.getId(), e.getProgrammeChoiceId(), progName,
                    e.getAdmissionScheme(), e.getEligibilityStatus(), e.getScore(), e.getUceStatus(), e.getUaceStatus(),
                    e.isEssentialsMet(), e.getALevelWeight(), e.getOLevelWeight(), e.getSchemeAdjustment(),
                    e.getCriteriaVersion(), e.getSummaryNote(), e.getEvaluatedAt(), e.getProgrammeRank(),
                    e.getSelectionStatus());
            })
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationAppealResponse> applicantAppeals(String reference, String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (applicationAppeals == null) return List.of();
        return applicationAppeals.findByInstitutionIdAndApplicationId(institutionId, application.getId()).stream()
            .map(a -> new AdmissionsDtos.ApplicationAppealResponse(a.getId(), a.getApplicationId(), a.getReason(), a.getStatus(), a.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationAppealResponse submitApplicantAppeal(String reference, String token, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Please provide a reason for your appeal");
        }
        if (applicationAppeals == null) {
            throw new IllegalStateException("Appeals are not currently available");
        }
        ApplicationAppeal appeal = new ApplicationAppeal(application.getId(), reason.trim());
        appeal.setStatus("SUBMITTED");
        appeal.assignInstitutionId(institutionId);
        applicationAppeals.save(appeal);
        application.record("Applicant submitted an appeal", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "APPLICANT_APPEAL_SUBMITTED", "ADMISSION_APPLICATION", application.getId().toString(), appeal.getId().toString());
        queueApplicantEmailSafely(institutionId, application,
            "Appeal received — " + application.getReference(),
            "We have received your appeal for application " + application.getReference()
                + ". The Admissions Committee will review it and notify you of the outcome.");
        return new AdmissionsDtos.ApplicationAppealResponse(appeal.getId(), appeal.getApplicationId(), appeal.getReason(), appeal.getStatus(), appeal.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationDefermentResponse> applicantDeferments(String reference, String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (applicationDeferments == null) return List.of();
        return applicationDeferments.findByInstitutionIdAndApplicationId(institutionId, application.getId()).stream()
            .map(d -> new AdmissionsDtos.ApplicationDefermentResponse(d.getId(), d.getApplicationId(), d.getReason(), d.getStatus(), d.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationDefermentResponse submitApplicantDeferment(String reference, String token, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Please provide a reason for your deferment request");
        }
        if (applicationDeferments == null) {
            throw new IllegalStateException("Deferment requests are not currently available");
        }
        ApplicationDeferment deferment = new ApplicationDeferment(application.getId(), reason.trim());
        deferment.setStatus("SUBMITTED");
        deferment.assignInstitutionId(institutionId);
        applicationDeferments.save(deferment);
        application.record("Applicant submitted a deferment request", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "APPLICANT_DEFERMENT_SUBMITTED", "ADMISSION_APPLICATION", application.getId().toString(), deferment.getId().toString());
        queueApplicantEmailSafely(institutionId, application,
            "Deferment request received — " + application.getReference(),
            "We have received your deferment request for application " + application.getReference()
                + ". Admissions will review your request and send you an update.");
        return new AdmissionsDtos.ApplicationDefermentResponse(deferment.getId(), deferment.getApplicationId(), deferment.getReason(), deferment.getStatus(), deferment.getCreatedAt());
    }

    private void queueApplicantEmailSafely(UUID institutionId, AdmissionApplication application, String subject, String body) {
        if (notifications == null || application == null || application.getEmail() == null || application.getEmail().isBlank()) return;
        try {
            notifications.queueSystemEmail(institutionId, null, application.getEmail(), subject, body);
        } catch (RuntimeException ignored) {
            // Email delivery queueing must not block core admissions transitions.
        }
    }

    private String provisionalAdmissionEmailBody(AdmissionApplication application, boolean accepted) {
        String programmeName = application.getOfferedChoice() == null
            ? application.getIntake()
            : application.getOfferedChoice().getProgramme().getName();
        StringBuilder body = new StringBuilder(accepted
            ? "Your acceptance of the provisional admission offer has been recorded."
            : "We are pleased to offer you provisional admission.");
        body.append("\n\nProgramme: ").append(programmeName)
            .append("\nIntake: ").append(application.getIntake())
            .append("\nApplication reference: ").append(application.getReference())
            .append("\nOffer status: ").append(application.getStage().name().replace('_', ' '))
            .append("\nOffer type: ").append(application.isOfferConditional() ? "Conditional" : "Unconditional")
            .append("\nResponse deadline: ").append(application.getOfferExpiresOn());
        if (application.isOfferConditional() && application.getOfferConditions() != null) {
            body.append("\nConditions: ").append(application.getOfferConditions());
        }
        body.append("\n\nApplication document status:\n")
            .append(String.join("\n", admissionDocumentStatusLines(application)))
            .append(accepted
                ? "\n\nYour provisional admission letter is saved in the Applicant Portal and can be downloaded whenever you need it."
                : "\n\nAfter you accept the offer, your provisional admission letter will be saved in the Applicant Portal for download.");
        return body.toString();
    }

    @Transactional(readOnly = true)
    public Page<AdmissionsDtos.ApplicationResponse> search(String query, AdmissionStage stage, String intake,
                                                            UUID programmeId, String queue, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        java.util.Optional<java.util.Set<UUID>> restrictedUnitIds = scopeService == null
            ? java.util.Optional.empty()
            : scopeService.scopedUnitIdsIfRestricted();
        String normalizedQuery = blankToNull(query);
        if (searchDatabaseSupport != null && searchDatabaseSupport.supportsFullText(normalizedQuery)) {
            boolean restricted = restrictedUnitIds.isPresent();
            java.util.Set<UUID> allowedUnits = restrictedUnitIds.orElse(java.util.Set.of());
            if (restricted && allowedUnits.isEmpty()) return Page.empty(pageable);
            List<String> allowedDepartmentIds = (restricted ? allowedUnits : java.util.Set.of(new UUID(0, 0)))
                .stream().map(UUID::toString).toList();
            Page<AdmissionApplication> page = applications.searchFullText(
                institutionId.toString(), normalizedQuery, stage == null ? null : stage.name(),
                blankToNull(intake), programmeId == null ? null : programmeId.toString(), blankToNull(queue),
                AdmissionDocumentStatus.VERIFIED.name(), restricted, allowedDepartmentIds,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
            return page.map(this::toResponse);
        }
        Page<AdmissionApplication> page = applications.search(institutionId, normalizedQuery, stage,
            blankToNull(intake), programmeId, blankToNull(queue), AdmissionDocumentStatus.VERIFIED, pageable);
        if (restrictedUnitIds.isPresent()) {
            java.util.Set<UUID> allowedUnits = restrictedUnitIds.get();
            List<AdmissionsDtos.ApplicationResponse> filtered = page.getContent().stream()
                .filter(app -> {
                    if (app.getOfferedChoice() != null && app.getOfferedChoice().getProgramme() != null) {
                        UUID deptId = app.getOfferedChoice().getProgramme().getDepartmentId();
                        if (deptId != null && allowedUnits.contains(deptId)) {
                            return true;
                        }
                    }
                    return app.getChoices().stream()
                        .map(AdmissionProgrammeChoice::getProgramme)
                        .anyMatch(p -> p != null && p.getDepartmentId() != null && allowedUnits.contains(p.getDepartmentId()));
                })
                .map(this::toResponse)
                .toList();
            return new org.springframework.data.domain.PageImpl<>(filtered, pageable, filtered.size());
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public com.server.TIMS.common.api.CursorPageResponse<AdmissionsDtos.ApplicationResponse> searchCursor(
            String query, AdmissionStage stage, String intake, UUID programmeId, String queue,
            String cursor, int size) {
        if (size < 1 || size > 100) throw new IllegalArgumentException("Cursor page size must be between 1 and 100");
        AdmissionCursor position = decodeCursor(cursor);
        UUID institutionId = TenantContext.requireInstitutionId();
        java.util.Optional<java.util.Set<UUID>> restrictedUnitIds = scopeService == null
            ? java.util.Optional.empty()
            : scopeService.scopedUnitIdsIfRestricted();
        boolean restricted = restrictedUnitIds.isPresent();
        java.util.Set<UUID> allowedUnits = restrictedUnitIds.orElse(java.util.Set.of());
        if (restricted && allowedUnits.isEmpty()) {
            return new com.server.TIMS.common.api.CursorPageResponse<>(List.of(), null, false);
        }
        java.util.Collection<UUID> queryUnits = restricted ? allowedUnits : List.of(new UUID(0, 0));
        List<AdmissionApplication> result;
        if (searchDatabaseSupport != null && searchDatabaseSupport.supportsFullText(blankToNull(query))) {
            List<String> allowedDepartmentIds = (restricted ? allowedUnits : java.util.Set.of(new UUID(0, 0)))
                .stream().map(UUID::toString).toList();
            result = applications.searchCursorFullText(
                institutionId.toString(), blankToNull(query), stage == null ? null : stage.name(),
                blankToNull(intake), programmeId == null ? null : programmeId.toString(), blankToNull(queue),
                AdmissionDocumentStatus.VERIFIED.name(), restricted, allowedDepartmentIds,
                position == null ? null : position.createdAt(),
                position == null ? null : position.id().toString(), PageRequest.of(0, size + 1));
        } else {
            result = applications.searchCursor(
                institutionId, blankToNull(query), stage, blankToNull(intake), programmeId, blankToNull(queue),
                AdmissionDocumentStatus.VERIFIED, restricted, queryUnits,
                position == null ? null : position.createdAt(), position == null ? null : position.id(),
                PageRequest.of(0, size + 1));
        }
        boolean hasNext = result.size() > size;
        List<AdmissionApplication> content = hasNext ? result.subList(0, size) : result;
        String nextCursor = hasNext ? encodeCursor(content.get(content.size() - 1)) : null;
        return new com.server.TIMS.common.api.CursorPageResponse<>(
            content.stream().map(this::toResponse).toList(), nextCursor, hasNext);
    }

    private String encodeCursor(AdmissionApplication application) {
        String value = application.getCreatedAt() + "\n" + application.getId();
        return java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private AdmissionCursor decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) return null;
        try {
            String[] parts = new String(java.util.Base64.getUrlDecoder().decode(cursor),
                java.nio.charset.StandardCharsets.UTF_8).split("\n", 2);
            if (parts.length != 2) throw new IllegalArgumentException();
            return new AdmissionCursor(java.time.Instant.parse(parts[0]), UUID.fromString(parts[1]));
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("The admissions cursor is invalid.", error);
        }
    }

    private record AdmissionCursor(java.time.Instant createdAt, UUID id) {}

    @Transactional(readOnly = true)
    public AdmissionsDtos.ApplicationResponse application(UUID id) {
        AdmissionApplication application = findApplication(id);
        assertApplicationInScope(application);
        return toResponse(application);
    }

    private void assertApplicationInScope(AdmissionApplication application) {
        if (scopeService == null) return;
        java.util.Optional<java.util.Set<UUID>> restrictedUnitIds = scopeService.scopedUnitIdsIfRestricted();
        if (restrictedUnitIds.isEmpty()) return;
        java.util.Set<UUID> allowedUnits = restrictedUnitIds.get();
        boolean matchesOffered = application.getOfferedChoice() != null
            && application.getOfferedChoice().getProgramme() != null
            && application.getOfferedChoice().getProgramme().getDepartmentId() != null
            && allowedUnits.contains(application.getOfferedChoice().getProgramme().getDepartmentId());
        boolean matchesChoice = application.getChoices().stream()
            .map(AdmissionProgrammeChoice::getProgramme)
            .anyMatch(p -> p != null && p.getDepartmentId() != null && allowedUnits.contains(p.getDepartmentId()));
        if (!matchesOffered && !matchesChoice) {
            throw new AccessDeniedException("This application is outside your assigned faculty or department scope");
        }
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse updateApplication(UUID id, AdmissionsDtos.ApplicationUpdateRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        Map<String, Object> before = applicationUpdateSnapshot(application);
        application.updateApplicantDetails(
            request.firstName() == null ? application.getFirstName() : request.firstName(),
            request.middleName() == null ? application.getMiddleName() : request.middleName(),
            request.lastName() == null ? application.getLastName() : request.lastName(),
            request.email() == null ? application.getEmail() : request.email(),
            request.phone() == null ? application.getPhone() : request.phone(),
            request.gender() == null ? application.getGender() : request.gender(),
            request.nationality() == null ? application.getNationality() : request.nationality(),
            request.district() == null ? application.getDistrict() : request.district(),
            request.location() == null ? application.getLocation() : request.location()
        );
        application.updateKinDetails(
            request.kinFirstName() == null ? application.getKinFirstName() : request.kinFirstName(),
            request.kinMiddleName() == null ? application.getKinMiddleName() : request.kinMiddleName(),
            request.kinLastName() == null ? application.getKinLastName() : request.kinLastName(),
            request.kinRelationship() == null ? application.getKinRelationship() : request.kinRelationship(),
            request.kinPhone() == null ? application.getKinPhone() : request.kinPhone(),
            request.kinEmail() == null ? application.getKinEmail() : request.kinEmail()
        );
        application.updateEducationDetails(
            request.previousInstitution() == null ? application.getPreviousInstitution() : request.previousInstitution(),
            request.qualification() == null ? application.getQualification() : request.qualification(),
            request.completionYear() == null ? application.getCompletionYear() : request.completionYear(),
            request.intake() == null ? application.getIntake() : request.intake(),
            request.studyMode() == null ? application.getStudyMode() : request.studyMode()
        );
        if (request.hasDisability() != null) {
            application.setDisabilityInformation(request.hasDisability(),
                request.disabilityDetails() == null ? application.getDisabilityDetails() : request.disabilityDetails());
        }
        applications.save(application);
        auditService.recordChanges(actorId(actorEmail), "UPDATE_APPLICATION", "ADMISSION_APPLICATION",
            id.toString(), application.getReference(), before, applicationUpdateSnapshot(application));
        return toResponse(application);
    }

    private Map<String, Object> applicationUpdateSnapshot(AdmissionApplication application) {
        return AuditService.snapshot(
            "firstName", application.getFirstName(),
            "middleName", application.getMiddleName(),
            "lastName", application.getLastName(),
            "email", application.getEmail(),
            "phone", application.getPhone(),
            "gender", application.getGender(),
            "nationality", application.getNationality(),
            "district", application.getDistrict(),
            "location", application.getLocation(),
            "previousInstitution", application.getPreviousInstitution(),
            "qualification", application.getQualification(),
            "completionYear", application.getCompletionYear(),
            "intake", application.getIntake(),
            "studyMode", application.getStudyMode());
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse recordStaffFormDownload(UUID id, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        UUID actor = actorId(actorEmail);
        application.record("Application form PDF generated", "STAFF", actor);
        applications.save(application);
        auditService.record(actor, "DOWNLOAD_FORM", "ADMISSION_APPLICATION", id.toString(), application.getReference());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse review(UUID id, AdmissionsDtos.ReviewRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        assertApplicationInScope(application);
        if (!reviewTransitions(application.getStage()).contains(request.stage())) {
            throw new IllegalArgumentException("That review transition is not available from the current stage");
        }
        if ((request.stage() == AdmissionStage.SCREENING || request.stage() == AdmissionStage.FACULTY_REVIEW)
            && (!application.isApplicationFeeVerified() || application.isDuplicateFlagged())) {
            throw new IllegalArgumentException(application.isDuplicateFlagged()
                ? "A possible duplicate identity requires staff review before screening or faculty review"
                : "A verified application fee payment is required before screening or faculty review");
        }
        if (List.of(AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW, AdmissionStage.APPROVED)
            .contains(request.stage())) {
            org.hibernate.Hibernate.initialize(application.getDocuments());
            java.util.List<String> missing = application.getDocuments().stream()
                .filter(AdmissionDocument::isRequired)
                .filter(item -> item.getStatus() != AdmissionDocumentStatus.VERIFIED)
                .map(AdmissionDocument::getName)
                .toList();
            if (!missing.isEmpty()) {
                throw new IllegalArgumentException("Required documents not yet verified: " + String.join(", ", missing));
            }
        }
        if (request.stage() == AdmissionStage.APPROVED) {
            evaluateEligibility(application, TenantContext.requireInstitutionId());
            if (application.isDuplicateFlagged()) {
                throw new IllegalArgumentException("A possible duplicate identity must be resolved before approval");
            }
            if ("INELIGIBLE".equals(application.getEligibilityStatus())) {
                throw new IllegalArgumentException("An ineligible application cannot be approved");
            }
        }
        if (application.getStage() == AdmissionStage.FACULTY_REVIEW
            && (request.stage() == AdmissionStage.APPROVED || request.stage() == AdmissionStage.WAITLISTED
                || request.stage() == AdmissionStage.REJECTED)) {
            requireEngineDecision("ADMISSION_REVIEW", application.getId(),
                request.stage() == AdmissionStage.REJECTED ? "REJECTED" : "APPROVED");
        }
        application.changeStage(request.stage());
        application.record(noteOrDefault(request.note(), "Application moved to " + request.stage()), "STAFF", actorId(actorEmail));
        if (request.stage() == AdmissionStage.FACULTY_REVIEW) {
            try {
                trySubmitApprovalEngine(application, "ADMISSION_REVIEW", "Review application " + application.getReference());
            } catch (Exception ignored) {
                // Approval engine submission failure must not block review advancement or mark the transaction rollback-only
            }
        }
        applications.save(application);
        auditService.record(actorId(actorEmail), "REVIEW", "ADMISSION_APPLICATION", id.toString(), request.stage().name());
        if (request.stage() == AdmissionStage.SCREENING || request.stage() == AdmissionStage.DOCUMENTS_PENDING
            || request.stage() == AdmissionStage.APPROVED || request.stage() == AdmissionStage.WAITLISTED
            || request.stage() == AdmissionStage.REJECTED) {
            String notePart = request.note() != null && !request.note().isBlank() ? "\n\nNote: " + request.note().trim() : "";
            String subject = switch (request.stage()) {
                case SCREENING -> "Application in screening — " + application.getReference();
                case DOCUMENTS_PENDING -> "Action required: documents pending — " + application.getReference();
                case APPROVED -> "Application approved — " + application.getReference();
                case WAITLISTED -> "Application waitlisted — " + application.getReference();
                case REJECTED -> "Application update — " + application.getReference();
                default -> "Application update — " + application.getReference();
            };
            String body = switch (request.stage()) {
                case SCREENING -> "Your application " + application.getReference() + " for " + application.getIntake() + " is now being screened by Admissions." + notePart;
                case DOCUMENTS_PENDING -> "Additional or corrected documents are required for your application " + application.getReference() + ". Please sign in to the applicant portal to upload them." + notePart;
                case APPROVED -> "Good news! Your application " + application.getReference() + " has been approved and is awaiting offer issuance." + notePart;
                case WAITLISTED -> "Your application " + application.getReference() + " has been placed on the waitlist for " + application.getIntake() + ". We will notify you if a seat becomes available." + notePart;
                case REJECTED -> "Thank you for applying to " + application.getIntake() + ". We regret to inform you that application " + application.getReference() + " was not successful at this time." + notePart;
                default -> "Your application " + application.getReference() + " moved to " + request.stage() + "." + notePart;
            };
            queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application, subject, body);
        }
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.BulkReviewResponse bulkReview(AdmissionsDtos.BulkReviewRequest request, String actorEmail) {
        int updated = 0;
        List<String> errors = new java.util.ArrayList<>();
        AdmissionsDtos.ReviewRequest single = new AdmissionsDtos.ReviewRequest(request.stage(), request.note());
        for (UUID applicationId : request.applicationIds()) {
            try {
                review(applicationId, single, actorEmail);
                updated++;
            } catch (RuntimeException ex) {
                errors.add(applicationId + ": " + (ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
            }
        }
        return new AdmissionsDtos.BulkReviewResponse(request.applicationIds().size(), updated, errors.size(), errors);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse recordNote(UUID id, String note, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        application.addDocumentEvent(note.trim(), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "NOTE", "ADMISSION_APPLICATION", id.toString(), note.trim());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse resolveDuplicateFlag(UUID id, String note, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        application.clearDuplicateFlag();
        application.record(noteOrDefault(note, "Possible duplicate identity reviewed and cleared"), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "CLEAR_DUPLICATE_FLAG", "ADMISSION_APPLICATION",
            id.toString(), noteOrDefault(note, "Duplicate flag cleared"));
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse offerAction(UUID id, AdmissionsDtos.OfferRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        assertApplicationInScope(application);
        AdmissionStage current = application.getStage();
        if (request.stage() == AdmissionStage.OFFER_ISSUED) {
            if (current != AdmissionStage.APPROVED && current != AdmissionStage.WAITLISTED) {
                throw new IllegalArgumentException("An offer can only be issued to an approved or waitlisted applicant");
            }
            if (request.programmeChoiceId() == null || request.expiresOn() == null) {
                throw new IllegalArgumentException("Select an offered programme and response deadline");
            }
            if (request.expiresOn().isBefore(localToday(TenantContext.requireInstitutionId()))) throw new IllegalArgumentException("Offer deadline must be today or later");
            if (!application.isApplicationFeeVerified() || application.isDuplicateFlagged()) {
                throw new IllegalArgumentException("Application fee and duplicate checks must be cleared before issuing an offer");
            }
            evaluateEligibility(application, TenantContext.requireInstitutionId());
            if ("INELIGIBLE".equals(application.getEligibilityStatus())) {
                throw new IllegalArgumentException("An ineligible applicant cannot receive an offer");
            }
            AdmissionProgrammeChoice choice = application.getChoices().stream()
                .filter(candidate -> candidate.getId().equals(request.programmeChoiceId())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The selected programme is not an applicant choice"));
            if (Boolean.TRUE.equals(request.conditional()) && (request.conditions() == null || request.conditions().isBlank())) {
                throw new IllegalArgumentException("Conditional offers must specify outstanding conditions");
            }
            var existingApproval = approvalInstances == null ? null
                : approvalInstances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
                    TenantContext.requireInstitutionId(), "ADMISSION_OFFER", application.getId().toString()).orElse(null);
            if (existingApproval == null && submitApprovalIfConfigured(application, "ADMISSION_OFFER",
                "ADMISSION_OFFER", "Issue offer " + application.getReference())) {
                application.record("Offer request routed for approval", "STAFF", actorId(actorEmail));
                applications.save(application);
                return toResponse(application);
            }
            requireEngineDecision("ADMISSION_OFFER", application.getId(), "APPROVED");
            AdmissionIntake intake = intakes.findByInstitutionIdAndNameIgnoreCase(TenantContext.requireInstitutionId(), application.getIntake())
                .orElseThrow(() -> new IllegalArgumentException("Admissions intake not found"));
            AdmissionIntakeCapacity capacity = intake.getProgrammeCapacities().stream()
                .filter(item -> item.getProgramme().getId().equals(choice.getProgramme().getId())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No seat capacity is configured for this programme"));
            List<AdmissionApplication> all = applications.findAllByInstitutionIdOrderByCreatedAtDesc(TenantContext.requireInstitutionId());
            long occupied = applications.countOccupiedSeats(
                TenantContext.requireInstitutionId(), intake.getName(), choice.getProgramme().getId());
            if (occupied >= capacity.getSeatCapacity()) {
                throw new IllegalArgumentException("No seats remaining for this programme");
            }
            application.issueOffer(choice, request.expiresOn(), Boolean.TRUE.equals(request.conditional()), trimToNull(request.conditions()));
        } else if (request.stage() == AdmissionStage.ACCEPTED && current == AdmissionStage.ACCEPTED) {
            return toResponse(application);
        } else if (request.stage() == AdmissionStage.ACCEPTED
            && (current == AdmissionStage.OFFER_ISSUED || current == AdmissionStage.DOCUMENTS_PENDING
                || current == AdmissionStage.SCREENING)
            && application.getOfferedChoice() != null) {
            if (application.getOfferExpiresOn() != null
                && application.getOfferExpiresOn().isBefore(localToday(TenantContext.requireInstitutionId()))) {
                throw new IllegalArgumentException("The offer response deadline has passed");
            }
            application.changeStage(AdmissionStage.ACCEPTED);
            attachAdmissionLetter(application);
        } else if (request.stage() == AdmissionStage.ACCEPTED) {
            throw new IllegalArgumentException("Offer acceptance requires an active issued offer; current stage is " + current);
        } else if (request.stage() == AdmissionStage.WAITLISTED && current == AdmissionStage.APPROVED) {
            application.changeStage(AdmissionStage.WAITLISTED);
        } else if (request.stage() == AdmissionStage.REJECTED
            && (current == AdmissionStage.APPROVED || current == AdmissionStage.WAITLISTED)) {
            application.changeStage(AdmissionStage.REJECTED);
        } else {
            throw new IllegalArgumentException("That offer decision is not available from the current stage");
        }
        String defaultMessage = request.stage() == AdmissionStage.OFFER_ISSUED
            ? "Offer issued for " + application.getOfferedChoice().getProgramme().getName()
            : request.stage() == AdmissionStage.ACCEPTED
                ? "Offer acceptance recorded by Admissions on the applicant's behalf"
                : "Offer decision changed to " + request.stage();
        application.record(noteOrDefault(request.note(), defaultMessage), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), request.stage().name(), "ADMISSION_APPLICATION", id.toString(), request.stage().name());
        if (request.stage() == AdmissionStage.OFFER_ISSUED) {
            queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application,
                "Provisional admission offer issued — " + application.getReference(),
                provisionalAdmissionEmailBody(application, false));
        } else if (request.stage() == AdmissionStage.ACCEPTED) {
            queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application,
                "Provisional admission accepted — " + application.getReference(),
                provisionalAdmissionEmailBody(application, true));
        } else if (request.stage() == AdmissionStage.WAITLISTED) {
            queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application,
                "Application waitlisted — " + application.getReference(),
                "Your application " + application.getReference() + " has been waitlisted for " + application.getIntake() + ". We will notify you if a seat opens.");
        } else if (request.stage() == AdmissionStage.REJECTED) {
            queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application,
                "Application decision — " + application.getReference(),
                "Thank you for applying for " + application.getIntake() + ". Unfortunately, we are unable to offer you admission for application " + application.getReference() + " at this time.");
        }
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse updateDocument(UUID applicationId, UUID documentId,
                                                              AdmissionsDtos.DocumentStatusRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        if (isAdmissionLetterDocument(document)) {
            throw new IllegalArgumentException("The provisional admission letter is generated by Admissions and cannot be reclassified");
        }
        document.changeStatus(request.status());
        boolean allRequiredVerified = application.getDocuments().stream()
            .filter(AdmissionDocument::isRequired)
            .allMatch(item -> item.getStatus() == AdmissionDocumentStatus.VERIFIED);
        if (allRequiredVerified && application.getOfferedChoice() == null
            && application.getStage() == AdmissionStage.DOCUMENTS_PENDING
            && application.isApplicationFeeVerified() && !application.isDuplicateFlagged()) {
            application.changeStage(AdmissionStage.SCREENING);
        } else if (request.status() != AdmissionDocumentStatus.VERIFIED && document.isRequired()
            && application.getOfferedChoice() == null
            && application.getStage() != AdmissionStage.PENDING_PAYMENT
            && application.getStage() != AdmissionStage.DOCUMENTS_PENDING) {
            application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        }
        String message = noteOrDefault(request.note(), document.getName() + " marked " + request.status());
        application.addDocumentEvent(message, "STAFF", actorId(actorEmail));
        refreshAdmissionLetterForDocumentChange(application, document);
        documents.save(document);
        applications.save(application);
        auditService.record(actorId(actorEmail), "DOCUMENT_STATUS", "ADMISSION_APPLICATION", applicationId.toString(),
            document.getName() + ": " + request.status());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse updateClearance(UUID id, AdmissionsDtos.ClearanceRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        if (application.getStage() != AdmissionStage.ACCEPTED) throw new IllegalArgumentException("Clearance is only available after offer acceptance");
        application.setClearance(request.identityVerified(), request.feesCleared());
        application.record(noteOrDefault(request.note(), "Pre-enrollment clearance updated"), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "CLEARANCE_UPDATE", "ADMISSION_APPLICATION", id.toString(), "Pre-enrollment clearance updated");
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse verifyApplicationFee(UUID id,
            AdmissionsDtos.FeeVerificationRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        if (feePayments.existsByInstitutionIdAndApplicationId(institutionId, id)) {
            throw new IllegalArgumentException("The application fee has already been verified");
        }
        String reference = request.paymentReference().trim();
        if (feePayments.existsByInstitutionIdAndPaymentReference(institutionId, reference)) {
            throw new IllegalArgumentException("That payment reference has already been recorded");
        }
        if (application.getApplicationFeeAmount().signum() <= 0
            || request.amount().compareTo(application.getApplicationFeeAmount()) != 0
            || !request.currency().trim().equalsIgnoreCase(application.getApplicationFeeCurrency())) {
            throw new IllegalArgumentException("Verified payment amount does not match the configured application fee");
        }
        AdmissionFeePayment payment = new AdmissionFeePayment(id, reference, request.amount(),
            request.currency().trim().toUpperCase(java.util.Locale.ROOT), actorId(actorEmail));
        payment.assignInstitutionId(institutionId);
        feePayments.save(payment);
        application.verifyApplicationFee();
        application.record("Application fee payment verified (" + reference + ")", "STAFF", actorId(actorEmail));
        auditService.record(actorId(actorEmail), "VERIFY_APPLICATION_FEE", "ADMISSION_APPLICATION",
            id.toString(), reference);
        return toResponse(application);
    }

    @Transactional
    public void verifyApplicationFeeFromProvider(UUID applicationId, String paymentReference,
            BigDecimal amount, String currency, String provider) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (paymentReference == null || paymentReference.isBlank() || paymentReference.trim().length() > 100) {
            throw new IllegalArgumentException("Provider payment reference is required and must be at most 100 characters");
        }
        if (amount == null || amount.signum() <= 0 || currency == null
            || !currency.trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("Provider application-fee amount and currency are invalid");
        }
        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        if (feePayments.existsByInstitutionIdAndApplicationId(institutionId, applicationId)) {
            throw new IllegalArgumentException("The application fee has already been verified");
        }
        String normalizedReference = paymentReference.trim();
        if (feePayments.existsByInstitutionIdAndPaymentReference(institutionId, normalizedReference)) {
            throw new IllegalArgumentException("That payment reference has already been recorded");
        }
        String normalizedCurrency = currency.trim().toUpperCase(java.util.Locale.ROOT);
        if (application.getApplicationFeeAmount().signum() <= 0
            || amount.compareTo(application.getApplicationFeeAmount()) != 0
            || !normalizedCurrency.equals(application.getApplicationFeeCurrency())) {
            throw new IllegalArgumentException("Provider payment does not match the application fee snapshot");
        }
        AdmissionFeePayment payment = new AdmissionFeePayment(applicationId, normalizedReference, amount,
            normalizedCurrency, null);
        payment.assignInstitutionId(institutionId);
        feePayments.save(payment);
        application.verifyApplicationFee();
        application.record("Application fee payment verified by " + provider.trim(), "SYSTEM", null);
        applications.save(application);
        auditService.recordForInstitution(institutionId, null, "VERIFY_APPLICATION_FEE",
            "ADMISSION_APPLICATION", applicationId.toString(), normalizedReference);
    }

    @Transactional
    public AdmissionEligibilityCriteria setEligibilityCriteria(AdmissionsDtos.EligibilityCriteriaRequest request) {
        return setEligibilityCriteria(request, "ADMISSIONS", null);
    }

    @Transactional
    public AdmissionEligibilityCriteria setEligibilityCriteria(AdmissionsDtos.EligibilityCriteriaRequest request,
                                                               String proposalRole, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actor = actorId(actorEmail);
        String intake = request.intake().trim();
        String scheme = request.admissionScheme() == null || request.admissionScheme().isBlank()
            ? "UACE_DIRECT" : request.admissionScheme().trim().toUpperCase(java.util.Locale.ROOT);
        String normalizedRole = proposalRole == null ? "" : proposalRole.trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("HOD", "DEAN", "ADMISSIONS").contains(normalizedRole)) {
            throw new IllegalArgumentException("Proposal role must be HOD, DEAN, or ADMISSIONS");
        }
        if (actor == null) throw new AccessDeniedException("The authenticated proposer could not be resolved");
        if ("HOD".equals(normalizedRole)) {
            requireAuthority("hod:dashboard");
            requireProgrammeScope(request.programmeId());
        } else if ("DEAN".equals(normalizedRole)) {
            requireAuthority("dean:dashboard");
            requireProgrammeScope(request.programmeId());
        } else if (!hasAuthority("admissions:intake:manage") && !hasAuthority("administration:manage")) {
            throw new AccessDeniedException("Only admissions administrators can create institution-wide criteria");
        }
        if (intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, intake).isEmpty()) {
            throw new IllegalArgumentException("Admissions intake not found");
        }
        programmes.findByIdAndInstitutionId(request.programmeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        AdmissionEligibilityCriteria existing = eligibilityCriteria
            .findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeOrderByVersionDesc(
                institutionId, intake, request.programmeId(), scheme)
            .orElse(null);
        if (existing != null && existing.getWorkflowStatus() != null
            && !List.of("DRAFT", "RETURNED", "REJECTED", "APPROVED").contains(existing.getWorkflowStatus())) {
            throw new IllegalArgumentException("A submitted criteria proposal cannot be edited");
        }
        if (existing != null && List.of("DRAFT", "RETURNED").contains(existing.getWorkflowStatus())
            && existing.getProposedBy() != null && !existing.getProposedBy().equals(actor)) {
            throw new AccessDeniedException("Only the original proposer can edit this draft");
        }
        AdmissionEligibilityCriteria criteria;
        if (existing == null || existing.isApproved()
            || "REJECTED".equals(existing.getWorkflowStatus())
            || (existing.getProposedBy() == null && !"ADMISSIONS".equals(normalizedRole))) {
            criteria = new AdmissionEligibilityCriteria(intake, request.programmeId(),
                request.minimumScore(), request.borderlineScore(), request.minimumSubjects(), request.subjectWeights());
            criteria.setAdmissionScheme(scheme);
            criteria.setVersion(existing == null ? 1 : existing.getVersion() + 1);
            criteria.assignInstitutionId(institutionId);
        } else {
            criteria = existing;
            criteria.update(request.minimumScore(), request.borderlineScore(), request.minimumSubjects(), request.subjectWeights());
        }
        if (request.minimumMatureAge() != null) criteria.setMinimumMatureAge(request.minimumMatureAge());
        if (request.matureExamValidityYears() != null) criteria.setMatureExamValidityYears(request.matureExamValidityYears());
        criteria.setRequirementNotes(request.requirementNotes());
        criteria.updateConfig(request.minimumUcePasses(), request.minimumUacePrincipalPasses(), request.sameSittingRequired(),
            request.essentialSubjects(), request.relevantSubjects(), request.desirableSubjects(), request.subsidiarySubjects(),
            request.maxPrincipalSubjects(), request.maxEssentialSubjects(), request.thirdBestEssentialWeight(),
            request.olevelGradeWeights(), request.subjectWeights(), request.availablePlaces(), request.selectionMethod(),
            request.tieBreaking(), request.schemeAdjustments(), request.effectiveFrom(), request.effectiveTo());
        criteria.startProposal(normalizedRole, actor, criteria.getVersion());
        AdmissionEligibilityCriteria saved = eligibilityCriteria.save(criteria);
        auditService.record(actor, "SAVE_ADMISSION_CRITERIA_DRAFT", "ADMISSION_ELIGIBILITY_CRITERIA",
            saved.getId().toString(), intake + " / " + request.programmeId() + " / " + scheme);
        return saved;
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.EligibilityCriteriaResponse getEligibilityCriteria(String intake, UUID programmeId) {
        return getEligibilityCriteria(intake, programmeId, "UACE_DIRECT");
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.EligibilityCriteriaResponse getEligibilityCriteria(String intake, UUID programmeId, String admissionScheme) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String scheme = admissionScheme == null || admissionScheme.isBlank()
            ? "UACE_DIRECT" : admissionScheme.trim().toUpperCase(java.util.Locale.ROOT);
        if (hasAuthority("admissions:criteria:propose")
            && !hasAuthority("admissions:intake:manage") && !hasAuthority("administration:manage")) {
            requireProgrammeScope(programmeId);
        }
        AdmissionEligibilityCriteria criteria = eligibilityCriteria
            .findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeOrderByVersionDesc(
                institutionId, intake.trim(), programmeId, scheme)
            .orElseThrow(() -> new IllegalArgumentException("Eligibility criteria not configured for this intake and programme"));
        return toEligibilityCriteriaResponse(criteria);
    }

    public AdmissionsDtos.EligibilityCriteriaResponse toEligibilityCriteriaResponse(AdmissionEligibilityCriteria criteria) {
        return new AdmissionsDtos.EligibilityCriteriaResponse(criteria.getIntake(), criteria.getProgrammeId(),
            criteria.getMinimumScore(), criteria.getBorderlineScore(), criteria.getMinimumSubjects(),
            criteria.getMinimumUcePasses(), criteria.getMinimumUacePrincipalPasses(), criteria.isSameSittingRequired(),
            criteria.getEssentialSubjects(), criteria.getRelevantSubjects(), criteria.getDesirableSubjects(),
            criteria.getSubsidiarySubjects(), criteria.getMaxPrincipalSubjects(), criteria.getMaxEssentialSubjects(),
            criteria.getThirdBestEssentialWeight(), criteria.getOlevelGradeWeights(), criteria.getSubjectWeights(),
            criteria.getAvailablePlaces(), criteria.getSelectionMethod(), criteria.getTieBreaking(),
            criteria.getSchemeAdjustments(), criteria.getEffectiveFrom(), criteria.getEffectiveTo(),
            criteria.isApproved(), criteria.getVersion(), criteria.getAdmissionScheme(),
            criteria.getMinimumMatureAge(), criteria.getMatureExamValidityYears(), criteria.getId(),
            criteria.getWorkflowStatus(), criteria.getProposalRole(), criteria.getProposedBy(), criteria.getProposedAt(),
            criteria.getEndorsedBy(), criteria.getEndorsedAt(), criteria.getReviewedBy(), criteria.getReviewedAt(),
            criteria.getReviewNote(), criteria.getRequirementNotes());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.EligibilityCriteriaResponse> eligibilityCriteriaProposals(String intake) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AdmissionEligibilityCriteria> items = eligibilityCriteria
            .findAllByInstitutionIdAndIntakeOrderByVersionDesc(institutionId, intake.trim());
        UUID actor = actorId(currentPrincipalName());
        boolean administrator = hasAuthority("administration:manage");
        boolean reviewer = hasAuthority("admissions:criteria:review") || administrator;
        if (reviewer) {
            return items.stream().filter(item -> "PENDING_ADMISSIONS".equals(item.getWorkflowStatus())
                    || administrator && actor != null && actor.equals(item.getProposedBy())
                        && item.getWorkflowStatus() != null
                        && List.of("DRAFT", "RETURNED").contains(item.getWorkflowStatus()))
                .map(this::toEligibilityCriteriaResponse).toList();
        }
        boolean dean = hasAuthority("dean:dashboard");
        boolean hod = hasAuthority("hod:dashboard");
        if (!dean && !hod) throw new AccessDeniedException("Academic leadership permission is required");
        java.util.Set<UUID> scopedProgrammes = scopeService == null ? java.util.Set.of()
            : scopeService.currentScope().accessibleProgrammes();
        return items.stream()
            .filter(item -> item.getProposedBy() != null && item.getProposedBy().equals(actor)
                || dean && "PENDING_DEAN".equals(item.getWorkflowStatus())
                    && scopedProgrammes.contains(item.getProgrammeId()))
            .map(this::toEligibilityCriteriaResponse).toList();
    }

    @Transactional
    public AdmissionsDtos.EligibilityCriteriaResponse submitEligibilityCriteriaProposal(UUID id, String actorEmail) {
        AdmissionEligibilityCriteria criteria = findCriteria(id);
        UUID actor = actorId(actorEmail);
        if (actor == null || !actor.equals(criteria.getProposedBy())) {
            throw new AccessDeniedException("Only the original proposer can submit this criteria draft");
        }
        if (!List.of("DRAFT", "RETURNED").contains(criteria.getWorkflowStatus())) {
            throw new IllegalArgumentException("Only a draft or returned proposal can be submitted");
        }
        if ("HOD".equals(criteria.getProposalRole())) requireProgrammeScope(criteria.getProgrammeId());
        if ("DEAN".equals(criteria.getProposalRole())) requireProgrammeScope(criteria.getProgrammeId());
        criteria.submitProposal();
        eligibilityCriteria.save(criteria);
        auditService.record(actor, "SUBMIT_ADMISSION_CRITERIA", "ADMISSION_ELIGIBILITY_CRITERIA",
            id.toString(), criteria.getWorkflowStatus());
        return toEligibilityCriteriaResponse(criteria);
    }

    @Transactional
    public AdmissionsDtos.EligibilityCriteriaResponse decideEligibilityCriteriaProposal(
        UUID id, AdmissionsDtos.EligibilityCriteriaDecisionRequest request, String actorEmail) {
        AdmissionEligibilityCriteria criteria = findCriteria(id);
        UUID actor = actorId(actorEmail);
        if (actor == null) throw new AccessDeniedException("The authenticated reviewer could not be resolved");
        String action = request.action().trim().toUpperCase(java.util.Locale.ROOT);
        String note = trimToNull(request.note());
        if (List.of("RETURN", "REJECT").contains(action) && note == null) {
            throw new IllegalArgumentException("A note is required when returning or rejecting a proposal");
        }
        if ("PENDING_DEAN".equals(criteria.getWorkflowStatus())) {
            requireAuthority("dean:dashboard");
            requireProgrammeScope(criteria.getProgrammeId());
            if (actor.equals(criteria.getProposedBy())) {
                throw new AccessDeniedException("A Dean cannot review their own criteria proposal");
            }
            switch (action) {
                case "ENDORSE" -> criteria.endorseProposal(actor, note);
                case "RETURN" -> criteria.decideProposal("RETURNED", actor, note);
                case "REJECT" -> criteria.decideProposal("REJECTED", actor, note);
                default -> throw new IllegalArgumentException("Dean decisions must be ENDORSE, RETURN, or REJECT");
            }
        } else if ("PENDING_ADMISSIONS".equals(criteria.getWorkflowStatus())) {
            if (!hasAuthority("admissions:criteria:review") && !hasAuthority("administration:manage")) {
                throw new AccessDeniedException("Admissions criteria review permission is required");
            }
            if (actor.equals(criteria.getProposedBy())) {
                throw new AccessDeniedException("A proposer cannot approve their own criteria");
            }
            String status = switch (action) {
                case "APPROVE" -> "APPROVED";
                case "RETURN" -> "RETURNED";
                case "REJECT" -> "REJECTED";
                default -> throw new IllegalArgumentException("Admissions decisions must be APPROVE, RETURN, or REJECT");
            };
            criteria.decideProposal(status, actor, note);
        } else {
            throw new IllegalArgumentException("This criteria proposal is not awaiting your decision");
        }
        eligibilityCriteria.save(criteria);
        auditService.record(actor, "DECIDE_ADMISSION_CRITERIA", "ADMISSION_ELIGIBILITY_CRITERIA",
            id.toString(), criteria.getWorkflowStatus() + (note == null ? "" : ": " + note));
        return toEligibilityCriteriaResponse(criteria);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.PublicEligibilityCriteriaResponse> publicEligibilityCriteria(
        String intake, String admissionScheme) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String scheme = admissionScheme == null || admissionScheme.isBlank()
            ? "UACE_DIRECT" : admissionScheme.trim().toUpperCase(java.util.Locale.ROOT);
        LocalDate today = localToday(institutionId);
        java.util.Map<UUID, AdmissionEligibilityCriteria> latestByProgramme = new java.util.LinkedHashMap<>();
        eligibilityCriteria
            .findAllByInstitutionIdAndIntakeAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
                institutionId, intake.trim(), scheme).stream()
            .filter(criteria -> criteria.getEffectiveFrom() == null || !today.isBefore(criteria.getEffectiveFrom()))
            .filter(criteria -> criteria.getEffectiveTo() == null || !today.isAfter(criteria.getEffectiveTo()))
            .forEach(criteria -> latestByProgramme.putIfAbsent(criteria.getProgrammeId(), criteria));
        java.util.Map<UUID, Programme> programmeById = programmes.findAllByInstitutionId(institutionId).stream()
            .collect(java.util.stream.Collectors.toMap(Programme::getId, programme -> programme));
        return latestByProgramme.values().stream()
            .filter(criteria -> programmeById.containsKey(criteria.getProgrammeId()))
            .map(criteria -> new AdmissionsDtos.PublicEligibilityCriteriaResponse(
                criteria.getProgrammeId(), programmeById.get(criteria.getProgrammeId()).getName(),
                criteria.getAdmissionScheme(), criteria.getVersion(), criteria.getMinimumScore(),
                criteria.getBorderlineScore(), criteria.getMinimumSubjects(), criteria.getMinimumUcePasses(),
                criteria.getMinimumUacePrincipalPasses(), criteria.isSameSittingRequired(),
                criteria.getEssentialSubjects(), criteria.getAvailablePlaces(), criteria.getSelectionMethod(),
                criteria.getEffectiveFrom(), criteria.getEffectiveTo(), criteria.getMinimumMatureAge(),
                criteria.getMatureExamValidityYears(), criteria.getRequirementNotes()))
            .toList();
    }

    private AdmissionEligibilityCriteria findCriteria(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return eligibilityCriteria.findById(id).filter(item -> institutionId.equals(item.getInstitutionId()))
            .orElseThrow(() -> new IllegalArgumentException("Eligibility criteria proposal not found"));
    }

    private void requireProgrammeScope(UUID programmeId) {
        if (scopeService == null) throw new IllegalStateException("Academic leadership scope is unavailable");
        scopeService.assertCanAccessProgramme(programmeId);
    }

    private void requireAuthority(String authority) {
        if (!hasAuthority(authority)) throw new AccessDeniedException("Missing required authority: " + authority);
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    private String currentPrincipalName() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? null : authentication.getName();
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse evaluateApplicantEligibility(UUID id) {
        AdmissionApplication application = findApplication(id);
        evaluateEligibility(application, TenantContext.requireInstitutionId());
        applications.save(application);
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse withdrawApplication(UUID id, String reason) {
        AdmissionApplication application = findApplication(id);
        if (application.getStage() == AdmissionStage.ENROLLED || application.getStage() == AdmissionStage.OFFER_ISSUED
            || application.getStage() == AdmissionStage.ACCEPTED) {
            throw new IllegalArgumentException("Application cannot be withdrawn at this stage");
        }
        application.changeStage(AdmissionStage.WITHDRAWN);
        application.record(reason == null || reason.isBlank() ? "Application withdrawn by applicant" : reason, "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "WITHDRAW", "ADMISSION_APPLICATION", id.toString(), reason == null ? "Withdrawn" : reason);
        queueApplicantEmailSafely(TenantContext.requireInstitutionId(), application,
            "Application withdrawn — " + application.getReference(),
            "Your application " + application.getReference() + " for " + application.getIntake() + " has been withdrawn.");
        return toResponse(application);
    }

    @Transactional
    public void approveEligibilityCriteria(String intake, UUID programmeId) {
        approveEligibilityCriteria(intake, programmeId, "UACE_DIRECT");
    }

    @Transactional
    public void approveEligibilityCriteria(String intake, UUID programmeId, String admissionScheme) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String scheme = admissionScheme == null || admissionScheme.isBlank()
            ? "UACE_DIRECT" : admissionScheme.trim().toUpperCase(java.util.Locale.ROOT);
        AdmissionEligibilityCriteria criteria = eligibilityCriteria
            .findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeOrderByVersionDesc(
                institutionId, intake.trim(), programmeId, scheme)
            .orElseThrow(() -> new IllegalArgumentException("Eligibility criteria not configured"));
        decideEligibilityCriteriaProposal(criteria.getId(),
            new AdmissionsDtos.EligibilityCriteriaDecisionRequest("APPROVE", null), currentPrincipalName());
    }

    @Transactional
    public void rankEligibleApplicants(String intake, UUID programmeId) {
        rankEligibleApplicants(intake, programmeId, "UACE_DIRECT");
    }

    @Transactional
    public void rankEligibleApplicants(String intake, UUID programmeId, String admissionScheme) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String scheme = admissionScheme == null || admissionScheme.isBlank()
            ? "UACE_DIRECT" : admissionScheme.trim().toUpperCase(java.util.Locale.ROOT);
        AdmissionEligibilityCriteria criteria = eligibilityCriteria
            .findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
                institutionId, intake.trim(), programmeId, scheme)
            .orElseThrow(() -> new IllegalArgumentException("Approved admission criteria are required before ranking"));
        LocalDate today = localToday(institutionId);
        if (criteria.getEffectiveFrom() != null && today.isBefore(criteria.getEffectiveFrom())
            || criteria.getEffectiveTo() != null && today.isAfter(criteria.getEffectiveTo())) {
            throw new IllegalArgumentException("Approved criteria are not effective for the current date");
        }
        if (applicationEvaluations == null) {
            throw new IllegalStateException("Programme-specific application evaluations are unavailable");
        }
        List<AdmissionApplication> eligibleApplications = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(app -> app.getIntake().equalsIgnoreCase(intake))
            .filter(app -> app.getAdmissionRoute() != null && scheme.equalsIgnoreCase(app.getAdmissionRoute()))
            .filter(app -> app.getChoices().stream().anyMatch(choice -> choice.getProgramme().getId().equals(programmeId)))
            .filter(app -> !app.isDuplicateFlagged())
            .filter(AdmissionApplication::isApplicationFeeVerified)
            .toList();
        if (eligibleApplications.isEmpty()) return;
        List<UUID> applicationIds = eligibleApplications.stream().map(AdmissionApplication::getId).toList();
        eligibleApplications.forEach(application -> application.getChoices().stream()
            .filter(choice -> choice.getProgramme().getId().equals(programmeId) && choice.getPriority() == 1)
            .findFirst().ifPresent(choice -> {
                application.setProgrammeRank(null);
                application.setSelectionStatus("NOT_SELECTED");
            }));
        java.util.Map<UUID, ApplicationEvaluation> evaluationsByChoice = applicationEvaluations
            .findAllByInstitutionIdAndApplicationIdIn(institutionId, applicationIds).stream()
            .collect(java.util.stream.Collectors.toMap(ApplicationEvaluation::getProgrammeChoiceId,
                evaluation -> evaluation, (first, latest) ->
                    first.getEvaluatedAt().isAfter(latest.getEvaluatedAt()) ? first : latest));
        List<RankedProgrammeChoice> ranked = eligibleApplications.stream()
            .map(application -> application.getChoices().stream()
                .filter(choice -> choice.getProgramme().getId().equals(programmeId))
                .map(choice -> {
                    ApplicationEvaluation evaluation = evaluationsByChoice.get(choice.getId());
                    return evaluation == null ? null : new RankedProgrammeChoice(application, choice, evaluation);
                }).filter(Objects::nonNull).findFirst().orElse(null))
            .filter(Objects::nonNull)
            .filter(item -> java.util.Objects.equals(item.evaluation().getCriteriaVersion(), criteria.getVersion()))
            .filter(item -> "ELIGIBLE".equals(item.evaluation().getEligibilityStatus())
                || "BORDERLINE".equals(item.evaluation().getEligibilityStatus()))
            .toList();
        boolean hasCurrentEvaluation = eligibleApplications.stream().flatMap(application -> application.getChoices().stream()
                .filter(choice -> choice.getProgramme().getId().equals(programmeId))
                .map(choice -> evaluationsByChoice.get(choice.getId())))
            .filter(Objects::nonNull)
            .anyMatch(evaluation -> java.util.Objects.equals(evaluation.getCriteriaVersion(), criteria.getVersion()));
        if (!hasCurrentEvaluation) {
            throw new IllegalArgumentException("Re-evaluate applicants against the approved criteria before ranking");
        }
        java.util.Comparator<RankedProgrammeChoice> tieComparator =
            "NEWEST_FIRST".equalsIgnoreCase(criteria.getTieBreaking())
                ? Comparator.comparing((RankedProgrammeChoice item) -> item.application().getCreatedAt(),
                    Comparator.reverseOrder())
                : Comparator.comparing((RankedProgrammeChoice item) -> item.application().getCreatedAt());
        Comparator<RankedProgrammeChoice> rankComparator = "FIRST_COME".equalsIgnoreCase(criteria.getSelectionMethod())
            ? Comparator.comparing((RankedProgrammeChoice item) -> item.application().getCreatedAt())
                .thenComparing(item -> item.application().getId().toString())
            : Comparator.comparing((RankedProgrammeChoice item) -> item.evaluation().getScore(),
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(tieComparator)
                .thenComparing(item -> item.application().getId().toString());
        List<RankedProgrammeChoice> ordered = ranked.stream().sorted(rankComparator).toList();
        int rank = 0;
        for (RankedProgrammeChoice item : ordered) {
            rank++;
            String selectionStatus = criteria.getAvailablePlaces() > 0 && rank <= criteria.getAvailablePlaces()
                ? "PROVISIONALLY_SELECTED" : "WAITLISTED";
            item.evaluation().recordSelection(rank, selectionStatus);
            if (item.choice().getPriority() == 1) {
                item.application().setProgrammeRank(rank);
                item.application().setSelectionStatus(selectionStatus);
            }
            applicationEvaluations.save(item.evaluation());
            applications.save(item.application());
        }
    }

    private record RankedProgrammeChoice(AdmissionApplication application, AdmissionProgrammeChoice choice,
                                         ApplicationEvaluation evaluation) {}

    @Transactional(readOnly = true)
    public AdmissionsDtos.AdmissionLetterVerificationResponse verifyAdmissionLetter(String verificationCode) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (verificationCode == null || !verificationCode.matches("[A-Fa-f0-9]{32}")) {
            throw new IllegalArgumentException("Admission-letter verification code is invalid");
        }
        AdmissionApplication application = applications
            .findByInstitutionIdAndAdmissionLetterVerificationCode(
                institutionId, verificationCode.toUpperCase(java.util.Locale.ROOT))
            .orElseThrow(() -> new IllegalArgumentException("Admission-letter verification code is invalid"));
        requireAcceptedOffer(application);
        String programmeName = application.getOfferedChoice() == null
            ? null : application.getOfferedChoice().getProgramme().getName();
        return new AdmissionsDtos.AdmissionLetterVerificationResponse(
            true, application.getStage().name(), application.getIntake(), programmeName,
            application.getOfferExpiresOn(), application.isOfferConditional());
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse convertConditionalOffer(UUID id, String evidenceNote, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        if (evidenceNote == null || evidenceNote.isBlank()) {
            throw new IllegalArgumentException("Record how the outstanding offer conditions were satisfied");
        }
        application.convertConditionalOffer();
        if (application.getStage() == AdmissionStage.ACCEPTED) attachAdmissionLetter(application);
        application.record("Conditional offer converted to unconditional: " + evidenceNote.trim(), "STAFF", actorId(actorEmail));
        auditService.record(actorId(actorEmail), "CONVERT_OFFER", "ADMISSION_APPLICATION", id.toString(),
            evidenceNote.trim());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.BatchOfferResponse batchIssueOffers(AdmissionsDtos.BatchOfferRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.expiresOn().isBefore(localToday(institutionId))) {
            throw new IllegalArgumentException("Offer deadline must be today or later");
        }
        AdmissionIntake intake = intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, request.intake().trim())
            .orElseThrow(() -> new IllegalArgumentException("Admissions intake not found"));
        AdmissionIntakeCapacity capacity = intake.getProgrammeCapacities().stream()
            .filter(item -> item.getProgramme().getId().equals(request.programmeId())).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No seat capacity is configured for this programme"));
        List<AdmissionApplication> all = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        long occupied = applications.countOccupiedSeats(institutionId, intake.getName(), request.programmeId());
        int seatsRemaining = Math.max(0, capacity.getSeatCapacity() - (int) occupied);
        int offerLimit = Math.min(request.maximumOffers(), seatsRemaining);
        all.stream().filter(app -> app.getIntake().equalsIgnoreCase(intake.getName()))
            .filter(app -> app.getStage() == AdmissionStage.APPROVED || app.getStage() == AdmissionStage.WAITLISTED)
            .filter(app -> app.getChoices().stream()
                .anyMatch(choice -> choice.getProgramme().getId().equals(request.programmeId())))
            .forEach(app -> evaluateEligibility(app, institutionId));
        applications.saveAll(all);
        List<AdmissionApplication> candidates = all.stream()
            .filter(app -> app.getIntake().equalsIgnoreCase(intake.getName()))
            .filter(app -> app.getStage() == AdmissionStage.APPROVED || app.getStage() == AdmissionStage.WAITLISTED)
            .filter(app -> app.isApplicationFeeVerified())
            .filter(app -> !app.isDuplicateFlagged() && !"INELIGIBLE".equals(app.getEligibilityStatus()))
            .filter(app -> app.getChoices().stream().anyMatch(choice -> choice.getProgramme().getId().equals(request.programmeId())))
            .sorted(java.util.Comparator.comparing(AdmissionApplication::getEligibilityScore,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                .thenComparing(AdmissionApplication::getCreatedAt))
            .toList();
        int issued = 0;
        int waitlisted = 0;
        int approvalPending = 0;
        List<UUID> affected = new java.util.ArrayList<>();
        for (AdmissionApplication candidate : candidates) {
            if (issued >= offerLimit) {
                if (candidate.getStage() != AdmissionStage.WAITLISTED) {
                    candidate.changeStage(AdmissionStage.WAITLISTED);
                    candidate.record("Waitlisted by batch offer allocation", "STAFF", actorId(actorEmail));
                    queueApplicantEmailSafely(institutionId, candidate,
                        "Application waitlisted — " + candidate.getReference(),
                        "Your application " + candidate.getReference() + " for " + candidate.getIntake()
                            + " has been placed on the waitlist due to current seat capacity. We will notify you if a seat becomes available.");
                    affected.add(candidate.getId());
                }
                waitlisted++;
                continue;
            }
            AdmissionProgrammeChoice choice = candidate.getChoices().stream()
                .filter(item -> item.getProgramme().getId().equals(request.programmeId())).findFirst().orElseThrow();
            var offerApproval = approvalInstances == null ? null
                : approvalInstances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
                    institutionId, "ADMISSION_OFFER", candidate.getId().toString()).orElse(null);
            if (offerApproval == null && submitApprovalIfConfigured(candidate, "ADMISSION_OFFER",
                "ADMISSION_OFFER", "Batch offer " + candidate.getReference())) {
                candidate.record("Batch offer request routed for approval", "STAFF", actorId(actorEmail));
                affected.add(candidate.getId());
                approvalPending++;
                continue;
            }
            if (offerApproval != null && !"APPROVED".equals(offerApproval.getStatus())) {
                approvalPending++;
                continue;
            }
            candidate.issueOffer(choice, request.expiresOn(), false, null);
            candidate.record("Batch offer issued for " + choice.getProgramme().getName(), "STAFF", actorId(actorEmail));
            queueApplicantEmailSafely(institutionId, candidate,
                "Provisional admission offer issued — " + candidate.getReference(),
                provisionalAdmissionEmailBody(candidate, false));
            auditService.record(actorId(actorEmail), "BATCH_OFFER_ISSUED", "ADMISSION_APPLICATION",
                candidate.getId().toString(), choice.getProgramme().getName());
            issued++;
            affected.add(candidate.getId());
        }
        applications.saveAll(candidates);
        auditService.record(actorId(actorEmail), "BATCH_ISSUE_OFFERS", "ADMISSION_INTAKE",
            intake.getId().toString(), "Issued " + issued + " offers for programme " + request.programmeId());
        return new AdmissionsDtos.BatchOfferResponse(issued, waitlisted, approvalPending, affected);
    }

    @Transactional
    public void processOfferAutomation(UUID institutionId) {
        LocalDate today = localToday(institutionId);
        List<AdmissionApplication> pendingPayment = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(app -> app.getStage() == AdmissionStage.PENDING_PAYMENT && app.getPaymentDeadline() != null).toList();
        for (AdmissionApplication application : pendingPayment) {
            if (application.getPaymentDeadline().isBefore(today)) {
                application.changeStage(AdmissionStage.EXPIRED);
                application.record("Application fee payment deadline expired", "SYSTEM", null);
                applications.save(application);
                sendOfferNotice(application, "Your application has expired",
                    "Your application for " + application.getIntake() + " expired because the application fee payment deadline of "
                        + application.getPaymentDeadline() + " has passed.");
                continue;
            }
            long daysUntilFeeDeadline = java.time.temporal.ChronoUnit.DAYS.between(today, application.getPaymentDeadline());
            if ((daysUntilFeeDeadline == 2 || daysUntilFeeDeadline == 1) && !today.equals(application.getLastOfferReminderOn())) {
                if (sendOfferNotice(application, "Application fee payment reminder",
                    "Your application fee for " + application.getReference() + " (" + application.getIntake()
                        + ") is due by " + application.getPaymentDeadline() + ". Sign in to generate your PRN and complete payment.")) {
                    application.recordOfferReminder(today);
                }
            }
        }
        List<AdmissionApplication> docsPending = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(app -> app.getStage() == AdmissionStage.DOCUMENTS_PENDING).toList();
        for (AdmissionApplication application : docsPending) {
            if (!today.equals(application.getLastOfferReminderOn()) && today.getDayOfWeek() == java.time.DayOfWeek.MONDAY) {
                if (sendOfferNotice(application, "Pending documents reminder",
                    "Your application " + application.getReference() + " for " + application.getIntake()
                        + " is still waiting on required documents. Please sign in to the applicant portal to upload them.")) {
                    application.recordOfferReminder(today);
                }
            }
        }
        List<AdmissionApplication> offers = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(app -> app.getStage() == AdmissionStage.OFFER_ISSUED && app.getOfferExpiresOn() != null).toList();
        for (AdmissionApplication application : offers) {
            if (application.getOfferExpiresOn().isBefore(today)) {
                UUID programmeId = application.getOfferedChoice() == null ? null
                    : application.getOfferedChoice().getProgramme().getId();
                application.changeStage(AdmissionStage.EXPIRED);
                application.record("Offer expired", "SYSTEM", null);
                applications.save(application);
                sendOfferNotice(application, "Your offer has expired",
                    "Your offer for " + application.getIntake() + " expired on " + application.getOfferExpiresOn() + ".");
                promoteWaitlisted(programmeId, application.getIntake());
                continue;
            }
            long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(today, application.getOfferExpiresOn());
            if ((daysRemaining == 7 || daysRemaining == 1) && !today.equals(application.getLastOfferReminderOn())) {
                if (sendOfferNotice(application, "Admission offer response reminder",
                    "Please respond to your offer by " + application.getOfferExpiresOn() + ".")) {
                    application.recordOfferReminder(today);
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile applicantDocumentFile(UUID documentId, String token) {
        AdmissionDocument document = documents.findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        AdmissionApplication application = documentApplication(document);
        verifyApplicantToken(application, token);
        requireAdmissionLetterAccepted(application, document);
        return storedFile(document);
    }

    @Transactional
    public DocumentStorageService.StoredFile applicantAdmissionLetterFile(String reference, String token) {
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(
            reference, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
        requireAcceptedOffer(application);
        return ensureAdmissionLetterFile(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse matriculate(UUID id, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        if (application.getStudentId() != null) {
            return toResponse(application);
        }
        if (application.getStage() != AdmissionStage.ACCEPTED) {
            throw new IllegalArgumentException("Central registration requires an accepted offer");
        }
        if (application.isDuplicateFlagged()) {
            throw new IllegalArgumentException("Resolve the possible duplicate identity before central registration");
        }
        if (application.getOfferedChoice() == null) {
            throw new IllegalArgumentException("No offered programme choice is recorded for this application");
        }
        if (application.getApplicantProfileConfirmedAt() == null) {
            throw new IllegalArgumentException("The applicant must confirm their registration profile first");
        }
        if (!application.isIdentityVerified()) {
            throw new IllegalArgumentException("Identity verification is required before central registration");
        }
        if (!application.isFeesCleared()) {
            throw new IllegalArgumentException("Fee clearance is required before central registration");
        }
        if (academicPeriods == null || enrolmentVerifications == null || financeService == null
            || studentNumberGenerator == null) {
            throw new IllegalStateException("Central registration dependencies are unavailable");
        }
        if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, application.getEmail())) {
            throw new IllegalArgumentException("A student record already exists for this applicant email");
        }
        AdmissionIntake intake = intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, application.getIntake())
            .orElseThrow(() -> new IllegalArgumentException("The applicant's admissions intake is no longer available"));
        if (intake.getAcademicPeriodId() == null) {
            throw new IllegalArgumentException("Map this admissions intake to its entry academic period before starting central registration");
        }
        AcademicPeriod academicPeriod = academicPeriods.findByIdAndInstitutionId(intake.getAcademicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("The intake's entry academic period is not available"));
        if (!academicPeriod.getAcademicYear().matches("^\\d{4}.*")) {
            throw new IllegalStateException("The entry academic period must start with a four-digit academic year");
        }
        int admissionYear = Integer.parseInt(academicPeriod.getAcademicYear().substring(0, 4));
        Student existingStudent = students.findByEmailIgnoreCaseAndInstitutionId(application.getEmail(), institutionId).orElse(null);
        String studentNumber = existingStudent != null
            ? existingStudent.getStudentNumber()
            : studentNumberGenerator.generate(institutionId,
                application.getOfferedChoice().getProgramme().getId(), admissionYear);
        Student student = existingStudent != null ? existingStudent : new Student(studentNumber, application.getFirstName(), application.getLastName(),
            application.getEmail(), application.getOfferedChoice().getProgramme().getId(), admissionYear);
        student.updateAdmissionProfile(application.getMiddleName(), application.getNationality(),
            application.getDistrict(), application.getStudyMode());
        student.changeStatus(StudentStatus.PENDING_REGISTRATION);
        if (application.getPersonId() != null) student.linkPerson(application.getPersonId());
        String kinName = String.join(" ", application.getKinFirstName(),
            application.getKinMiddleName() == null ? "" : application.getKinMiddleName(),
            application.getKinLastName()).replaceAll("\\s+", " ").trim();
        String address = application.getDistrict() == null || application.getDistrict().isBlank()
            ? application.getLocation()
            : application.getLocation() + ", " + application.getDistrict();
        student.updateProfile(application.getPhone(), application.getDateOfBirth(), application.getGender(),
            address, kinName, application.getKinRelationship(), application.getKinPhone(), application.getKinEmail());
        student.assignInstitutionId(institutionId);
        UUID inheritedCampusId = application.getCampusId() != null ? application.getCampusId() : intake.getCampusId();
        if (inheritedCampusId != null) {
            student.assignCampus(inheritedCampusId);
        }
        students.save(student);
        if (personIdentityLinks != null && application.getPersonId() != null) {
            personIdentityLinks.link(institutionId, application.getPersonId(),
                application.getId(), student.getId(), null, null);
        }
        UUID actorUserId = actorId(actorEmail);
        if (actorUserId == null) throw new IllegalStateException("Authenticated matriculation actor could not be resolved");
        StudentStatusHistory initialStatus = new StudentStatusHistory(student.getId(), null, StudentStatus.PENDING_REGISTRATION,
            "Provisional student record created for central registration", null, actorUserId);
        initialStatus.assignInstitutionId(institutionId);
        studentStatusHistory.save(initialStatus);
        application.setStudentId(student.getId());
        EnrolmentVerification verification = new EnrolmentVerification(student.getId());
        verification.assignInstitutionId(institutionId);
        verification.beginCentralRegistration(application.getId(), academicPeriod.getId(),
            application.getApplicantProfileConfirmedAt() != null, !application.isOfferConditional(), false, false);
        enrolmentVerifications.save(verification);
        if (financeService.billSemesterRegistration(student.getId(), academicPeriod.getId()).isEmpty()) {
            throw new IllegalStateException("No applicable fee schedule was found for this programme and entry academic period; configure the fees before starting central registration");
        }
        application.record("Central registration started; pending Registry verification as " + studentNumber,
            "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "START_CENTRAL_REGISTRATION", "ADMISSION_APPLICATION",
            id.toString(), studentNumber);
        queueApplicantEmailSafely(institutionId, application,
            "Welcome! Central registration started — " + studentNumber,
            "Your application " + application.getReference() + " has progressed to central registration for "
                + application.getIntake() + ". Your provisional student number is " + studentNumber
                + ". Sign in to your portal for next steps and fee settlement details.");
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.IntakeResponse createIntake(AdmissionsDtos.IntakeRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (intakes.existsByInstitutionIdAndNameIgnoreCase(institutionId, request.name().trim())) throw new IllegalArgumentException("An intake with that name already exists");
        AdmissionIntake intake = new AdmissionIntake(request.name().trim(), request.opensOn(), request.closesOn(),
            request.active(), request.applicationFeeAmount() == null ? java.math.BigDecimal.ZERO : request.applicationFeeAmount());
        intake.assignAcademicPeriod(requireAcademicPeriod(request.academicPeriodId(), institutionId).getId());
        intake.assignCampus(request.campusId());
        intake.assignInstitutionId(institutionId);
        addIntakeCapacities(intake, request.programmeCapacities());
        intakes.save(intake);
        auditService.record(actorId(actorEmail), "CREATE", "ADMISSION_INTAKE", intake.getId().toString(), intake.getName());
        return toResponse(intake);
    }

    @Transactional
    public AdmissionsDtos.IntakeResponse updateIntake(UUID id, AdmissionsDtos.IntakeRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionIntake intake = intakes.findByIdAndInstitutionId(id, institutionId).orElseThrow(() -> new IllegalArgumentException("Admissions intake not found"));
        Map<String, Object> before = intakeUpdateSnapshot(intake);
        String normalizedName = request.name().trim();
        if (intakes.existsByInstitutionIdAndNameIgnoreCaseAndIdNot(institutionId, normalizedName, id)) {
            throw new IllegalArgumentException("An intake with that name already exists");
        }
        intake.update(normalizedName, request.opensOn(), request.closesOn(), request.active(),
            request.applicationFeeAmount() == null ? intake.getApplicationFeeAmount() : request.applicationFeeAmount());
        intake.assignCampus(request.campusId());
        intake.assignAcademicPeriod(requireAcademicPeriod(request.academicPeriodId(), institutionId).getId());
        intakes.saveAndFlush(intake);
        addIntakeCapacities(intake, request.programmeCapacities());
        auditService.recordChanges(actorId(actorEmail), "UPDATE", "ADMISSION_INTAKE", id.toString(),
            intake.getName(), before, intakeUpdateSnapshot(intake));
        return toResponse(intake);
    }

    private Map<String, Object> intakeUpdateSnapshot(AdmissionIntake intake) {
        return AuditService.snapshot(
            "name", intake.getName(),
            "opensOn", intake.getOpensOn(),
            "closesOn", intake.getClosesOn(),
            "active", intake.isActive(),
            "applicationFeeAmount", intake.getApplicationFeeAmount(),
            "academicPeriodId", intake.getAcademicPeriodId(),
            "campusId", intake.getCampusId(),
            "programmeCapacities", intake.getProgrammeCapacities().stream()
                .map(capacity -> capacity.getProgramme().getCode() + ":" + capacity.getSeatCapacity())
                .sorted()
                .toList());
    }

    @Transactional
    public AdmissionsDtos.IntakeResponse changeIntakeStatus(UUID id, boolean active, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionIntake intake = intakes.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admissions intake not found"));
        intake.changeStatus(active);
        auditService.record(actorId(actorEmail), active ? "ACTIVATE" : "DEACTIVATE",
            "ADMISSION_INTAKE", id.toString(), intake.getName());
        return toResponse(intake);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.IntakeResponse> intakes() {
        return intakes.findAllByInstitutionIdOrderByOpensOnDesc(TenantContext.requireInstitutionId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile documentFile(UUID applicationId, UUID documentId) {
        AdmissionApplication application = findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        requireAdmissionLetterAccepted(application, document);
        return storedFile(document);
    }

    @Transactional
    public DocumentStorageService.StoredFile admissionLetterFile(UUID applicationId) {
        AdmissionApplication application = findApplication(applicationId);
        assertApplicationInScope(application);
        requireAcceptedOffer(application);
        return ensureAdmissionLetterFile(application);
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.SummaryResponse summary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AdmissionApplication> all = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        List<AdmissionsDtos.StageCount> stageCounts = java.util.Arrays.stream(AdmissionStage.values())
            .map(stage -> new AdmissionsDtos.StageCount(stage, applications.countByInstitutionIdAndStage(institutionId, stage))).toList();
        List<AdmissionsDtos.IntakeCount> intakeCounts = all.stream().map(AdmissionApplication::getIntake).distinct()
            .sorted().map(intake -> new AdmissionsDtos.IntakeCount(intake, applications.countByInstitutionIdAndIntake(institutionId, intake))).toList();
        long clearancesOutstanding = all.stream()
            .filter(application -> application.getStage() == AdmissionStage.ACCEPTED
                && (!application.isIdentityVerified() || !application.isFeesCleared()))
            .count();
        return new AdmissionsDtos.SummaryResponse(all.size(), stageCounts, intakeCounts,
            documents.countByInstitutionIdAndStatus(institutionId, AdmissionDocumentStatus.RECEIVED),
            documents.countByInstitutionIdAndRequiredTrueAndStatus(institutionId, AdmissionDocumentStatus.MISSING),
            applications.countByInstitutionIdAndStage(institutionId, AdmissionStage.OFFER_ISSUED),
            clearancesOutstanding,
            applications.countByInstitutionIdAndStage(institutionId, AdmissionStage.ACCEPTED));
    }

    private AdmissionApplication findApplication(UUID id) {
        return applications.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
    }

    private void evaluateEligibility(AdmissionApplication application, UUID institutionId) {
        String scheme = application.getAdmissionRoute() == null || application.getAdmissionRoute().isBlank()
            ? "UACE_DIRECT" : application.getAdmissionRoute().trim().toUpperCase(java.util.Locale.ROOT);
        java.time.LocalDate today = localToday(institutionId);
        java.util.Map<UUID, AdmissionEligibilityCriteria> activeCriteriaByProgramme =
            activeApprovedCriteriaByProgramme(institutionId, application.getIntake(), scheme, today);
        java.util.Map<UUID, ApplicationEvaluation> evaluationCache = new java.util.HashMap<>();
        if (applicationEvaluations != null && application.getId() != null) {
            applicationEvaluations
                .findAllByInstitutionIdAndApplicationIdOrderByEvaluatedAtDesc(institutionId, application.getId())
                .forEach(evaluation -> evaluationCache.putIfAbsent(evaluation.getProgrammeChoiceId(), evaluation));
        }
        // Non-UACE direct-entry routes are not scored with the UACE weighting engine.
        if (!"UACE_DIRECT".equals(scheme)) {
            if ("DIPLOMA_ENTRY".equalsIgnoreCase(application.getAdmissionRoute())) {
                String cls = application.getDiplomaClassification();
                boolean ok = cls != null && (cls.toLowerCase().contains("credit") || cls.toLowerCase().contains("second"));
                application.setUceStatus(ok ? "ELIGIBLE" : "INELIGIBLE");
                application.setUaceStatus("NOT_APPLICABLE");
                application.setEligibility(application.getEligibilityScore(), ok ? "ELIGIBLE" : "INELIGIBLE");
                saveNonUaceEvaluations(application, institutionId, activeCriteriaByProgramme,
                    "Diploma classification " + (ok ? "meets" : "does not meet") + " the route policy",
                    evaluationCache);
                return;
            }
            if ("HEC_ENTRY".equalsIgnoreCase(application.getAdmissionRoute())) {
                String cls = application.getHecClassification();
                boolean ok = cls != null && cls.toLowerCase().contains("credit");
                application.setUceStatus(ok ? "ELIGIBLE" : "INELIGIBLE");
                application.setUaceStatus("NOT_APPLICABLE");
                application.setEligibility(application.getEligibilityScore(), ok ? "ELIGIBLE" : "INELIGIBLE");
                saveNonUaceEvaluations(application, institutionId, activeCriteriaByProgramme,
                    "HEC classification " + (ok ? "meets" : "does not meet") + " the route policy",
                    evaluationCache);
                return;
            }
            if ("MATURE_AGE_ENTRY".equalsIgnoreCase(application.getAdmissionRoute())) {
                java.math.BigDecimal score = application.getMatureExamScore();
                java.math.BigDecimal pass = application.getMaturePassMark();
                boolean scoreOk = score != null && pass != null && score.compareTo(pass) >= 0;
                boolean eligibleForAnyChoice = false;
                for (AdmissionProgrammeChoice choice : application.getChoices()) {
                    AdmissionEligibilityCriteria criteria = activeCriteriaByProgramme.get(choice.getProgramme().getId());
                    int minAge = criteria == null ? 22 : criteria.getMinimumMatureAge();
                    int validityYears = criteria == null ? 2 : criteria.getMatureExamValidityYears();
                    boolean examValid = application.getMatureExamYear() == null
                        || today.getYear() - application.getMatureExamYear() <= validityYears;
                    boolean ageOk = application.getDateOfBirth() == null
                        || java.time.Period.between(application.getDateOfBirth(), today).getYears() >= minAge;
                    boolean ok = scoreOk && examValid && ageOk;
                    eligibleForAnyChoice |= ok;
                    String notes = criteria == null ? null : criteria.getRequirementNotes();
                    String summary = "Mature-age exam, age, and validity checks "
                        + (ok ? "passed" : "did not pass");
                    if (notes != null) summary += ". Approved requirements: " + notes;
                    saveChoiceEvaluation(application, choice, institutionId, ok ? "ELIGIBLE" : "INELIGIBLE",
                        score, ok ? "ELIGIBLE" : "INELIGIBLE", "NOT_APPLICABLE", false,
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        criteria == null ? null : criteria.getVersion(), summary, evaluationCache);
                }
                application.setUceStatus(eligibleForAnyChoice ? "ELIGIBLE" : "INELIGIBLE");
                application.setUaceStatus("NOT_APPLICABLE");
                application.setEligibility(score, eligibleForAnyChoice ? "ELIGIBLE" : "INELIGIBLE");
                return;
            }
            if ("DEGREE_HOLDERS_ENTRY".equalsIgnoreCase(application.getAdmissionRoute())) {
                boolean ok = application.getDegreeClassification() != null && !application.getDegreeClassification().isBlank()
                    && application.getDegreeUniversity() != null && !application.getDegreeUniversity().isBlank();
                application.setUceStatus(ok ? "ELIGIBLE" : "INELIGIBLE");
                application.setUaceStatus("NOT_APPLICABLE");
                application.setEligibility(application.getEligibilityScore(), ok ? "ELIGIBLE" : "INELIGIBLE");
                saveNonUaceEvaluations(application, institutionId, activeCriteriaByProgramme,
                    "Degree classification and institution " + (ok ? "provided" : "incomplete"),
                    evaluationCache);
                return;
            }
            if ("MASTERS_ENTRY".equalsIgnoreCase(application.getAdmissionRoute())) {
                boolean ok = application.getMastersClassification() != null
                    && !application.getMastersClassification().isBlank()
                    && application.getMastersUniversity() != null && !application.getMastersUniversity().isBlank();
                application.setUceStatus(ok ? "ELIGIBLE" : "INELIGIBLE");
                application.setUaceStatus("NOT_APPLICABLE");
                application.setEligibility(application.getEligibilityScore(), ok ? "ELIGIBLE" : "INELIGIBLE");
                saveNonUaceEvaluations(application, institutionId, activeCriteriaByProgramme,
                    "Master's classification and institution " + (ok ? "provided" : "incomplete"),
                    evaluationCache);
                return;
            }
            application.setUceStatus("UNDER_REVIEW");
            application.setUaceStatus("UNDER_REVIEW");
            application.setEligibility(application.getEligibilityScore(), "UNDER_REVIEW");
            saveNonUaceEvaluations(application, institutionId, activeCriteriaByProgramme,
                "This admission route requires manual Admissions review", evaluationCache);
            return;
        }
        java.util.List<AdmissionAcademicResult> uceResults = new java.util.ArrayList<>();
        java.util.List<AdmissionAcademicResult> uaceResults = new java.util.ArrayList<>();
        application.getAcademicResults().forEach(uceResults::add);
        application.getEducationRecords().forEach(record -> {
            if ("UACE".equalsIgnoreCase(record.getLevel())) {
                record.getAcademicResults().forEach(uaceResults::add);
            } else if ("UCE".equalsIgnoreCase(record.getLevel())) {
                record.getAcademicResults().forEach(uceResults::add);
            }
        });
        java.util.Map<AdmissionProgrammeChoice, AdmissionEligibilityCriteria> criteriaByChoice = new java.util.LinkedHashMap<>();
        for (AdmissionProgrammeChoice choice : application.getChoices()) {
            AdmissionEligibilityCriteria approvedCriteria = activeCriteriaByProgramme.get(choice.getProgramme().getId());
            if (approvedCriteria != null) {
                criteriaByChoice.put(choice, approvedCriteria);
            }
        }
        if (criteriaByChoice.isEmpty()) {
            java.math.BigDecimal score = eligibilityAcademicResults(application).stream().map(result -> gradePoints(result.getGrade()))
                .filter(java.util.Objects::nonNull).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            application.setEligibility(score, "NOT_CONFIGURED");
            application.setUceStatus("NOT_CONFIGURED");
            application.setUaceStatus("NOT_CONFIGURED");
            return;
        }
        java.math.BigDecimal highestScore = java.math.BigDecimal.ZERO;
        boolean eligible = false;
        boolean borderline = false;
        boolean uceMet = true;
        boolean uaceMet = true;
        for (java.util.Map.Entry<AdmissionProgrammeChoice, AdmissionEligibilityCriteria> entry : criteriaByChoice.entrySet()) {
            AdmissionProgrammeChoice choice = entry.getKey();
            AdmissionEligibilityCriteria criteria = entry.getValue();
            long submittedSubjects = distinctGradedSubjectCount(application);
            if (submittedSubjects < criteria.getMinimumSubjects()) {
                uceMet = false;
                uaceMet = false;
                saveChoiceEvaluation(application, choice, institutionId, "INELIGIBLE", java.math.BigDecimal.ZERO,
                    "PENDING", "PENDING", false, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO, criteria.getVersion(),
                    "Requires at least " + criteria.getMinimumSubjects() + " distinct graded subjects; found "
                        + submittedSubjects, evaluationCache);
                continue;
            }
            // Rule 1 & 2: minimum UCE passes
            long ucePasses = uceResults.stream().filter(r -> gradePoints(r.getGrade()) != null
                && gradePoints(r.getGrade()).compareTo(java.math.BigDecimal.ZERO) > 0).count();
            if (ucePasses < criteria.getMinimumUcePasses()) {
                uceMet = false;
                saveChoiceEvaluation(application, choice, institutionId, "INELIGIBLE", java.math.BigDecimal.ZERO,
                    "INELIGIBLE", "PENDING", false, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO, criteria.getVersion(), "Below minimum UCE passes (" + criteria.getMinimumUcePasses() + ")",
                    evaluationCache);
                continue; // ineligible for this programme
            }
            // Rule 1 & 2: minimum UACE principal passes + same sitting check
            List<AdmissionEducationRecord> uaceRecords = application.getEducationRecords().stream()
                .filter(rec -> "UACE".equalsIgnoreCase(rec.getLevel())).toList();
            if (criteria.isSameSittingRequired() && uaceRecords.size() > 1) {
                long distinctSittings = uaceRecords.stream()
                    .map(rec -> rec.getCompletionYear() + "|" + (rec.getCentreNumber() == null ? "" : rec.getCentreNumber().trim().toUpperCase(java.util.Locale.ROOT)))
                    .distinct().count();
                if (distinctSittings > 1) {
                    uaceMet = false;
                    saveChoiceEvaluation(application, choice, institutionId, "INELIGIBLE", java.math.BigDecimal.ZERO,
                        "ELIGIBLE", "INELIGIBLE", false, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO,
                        java.math.BigDecimal.ZERO, criteria.getVersion(), "UACE results must be from the same sitting",
                        evaluationCache);
                    continue;
                }
            }
            long uacePrincipalPasses = uaceResults.stream().filter(r -> gradePoints(r.getGrade()) != null
                && gradePoints(r.getGrade()).compareTo(java.math.BigDecimal.ZERO) > 0).count();
            if (uacePrincipalPasses < criteria.getMinimumUacePrincipalPasses()) {
                uaceMet = false;
                saveChoiceEvaluation(application, choice, institutionId, "INELIGIBLE", java.math.BigDecimal.ZERO,
                    "ELIGIBLE", "INELIGIBLE", false, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO, criteria.getVersion(), "Below minimum UACE principal passes (" + criteria.getMinimumUacePrincipalPasses() + ")",
                    evaluationCache);
                continue;
            }
            // Rule 2: essential subjects must be principal passes (case-insensitive)
            java.util.Set<String> essentials = criteria.getEssentialSubjects().stream()
                .map(s -> s.trim().toUpperCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
            boolean essentialsMet = essentials.isEmpty() || essentials.stream().allMatch(es ->
                uaceResults.stream().anyMatch(r -> r.getSubject().trim().equalsIgnoreCase(es)
                    && gradePoints(r.getGrade()) != null && gradePoints(r.getGrade()).compareTo(java.math.BigDecimal.ZERO) > 0));
            if (!essentialsMet) {
                saveChoiceEvaluation(application, choice, institutionId, "INELIGIBLE", java.math.BigDecimal.ZERO,
                    "ELIGIBLE", "ELIGIBLE", false, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO, criteria.getVersion(), "Missing required essential subject pass",
                    evaluationCache);
                continue;
            }
            // Rule 3-5: A-Level weighted score with subject limits (top maxEssentialSubjects -> x3, 3rd+ -> thirdBestEssentialWeight)
            java.util.List<java.util.Map.Entry<String, java.math.BigDecimal>> essentialEntries = new java.util.ArrayList<>();
            for (AdmissionAcademicResult r : uaceResults) {
                String subj = r.getSubject().trim().toUpperCase(java.util.Locale.ROOT);
                if (essentials.contains(subj)) {
                    java.math.BigDecimal gp = gradePoints(r.getGrade());
                    if (gp != null) essentialEntries.add(java.util.Map.entry(subj, gp));
                }
            }
            essentialEntries.sort((a, b) -> b.getValue().compareTo(a.getValue()));
            java.util.Set<String> thirdBestEssentials = new java.util.HashSet<>();
            int maxEss = Math.max(1, criteria.getMaxEssentialSubjects());
            for (int i = maxEss; i < essentialEntries.size(); i++) {
                thirdBestEssentials.add(essentialEntries.get(i).getKey());
            }
            java.util.List<java.util.Map.Entry<String, java.math.BigDecimal>> subjectScores = new java.util.ArrayList<>();
            for (AdmissionAcademicResult r : uaceResults) {
                java.math.BigDecimal gp = gradePoints(r.getGrade());
                if (gp == null) continue;
                String subject = r.getSubject().trim().toUpperCase(java.util.Locale.ROOT);
                java.math.BigDecimal weight = java.math.BigDecimal.ONE;
                if (essentials.contains(subject)) {
                    weight = thirdBestEssentials.contains(subject)
                        ? new java.math.BigDecimal(criteria.getThirdBestEssentialWeight())
                        : new java.math.BigDecimal(3);
                } else if (criteria.getRelevantSubjects().stream().anyMatch(s -> s.trim().equalsIgnoreCase(subject))) {
                    weight = new java.math.BigDecimal(2);
                } else if (criteria.getDesirableSubjects().stream().anyMatch(s -> s.trim().equalsIgnoreCase(subject))) {
                    weight = java.math.BigDecimal.ONE;
                } else {
                    java.math.BigDecimal configuredWeight = criteria.getSubjectWeights().get(subject);
                    if (configuredWeight != null) weight = configuredWeight;
                }
                // subsidiary subjects carry 1 point
                if (criteria.getSubsidiarySubjects().stream().anyMatch(s -> s.trim().equalsIgnoreCase(subject))) {
                    gp = java.math.BigDecimal.ONE;
                }
                subjectScores.add(java.util.Map.entry(subject, gp.multiply(weight)));
            }
            // limit to maxPrincipalSubjects best scores
            subjectScores.sort((a, b) -> b.getValue().compareTo(a.getValue()));
            int limit = Math.min(criteria.getMaxPrincipalSubjects(), subjectScores.size());
            java.math.BigDecimal aLevelWeight = java.math.BigDecimal.ZERO;
            for (int i = 0; i < limit; i++) {
                aLevelWeight = aLevelWeight.add(subjectScores.get(i).getValue());
            }
            // Rule 6: O-Level contribution (Ugandan UCE scale: D1-D2=0.3, C3-C6=0.2, P7-P8=0.1, F9=0.0)
            java.math.BigDecimal oLevelWeight = java.math.BigDecimal.ZERO;
            for (AdmissionAcademicResult r : uceResults) {
                String rawGrade = r.getGrade() == null ? "" : r.getGrade().trim().toUpperCase(java.util.Locale.ROOT);
                java.math.BigDecimal ow = criteria.getOlevelGradeWeights().get(rawGrade);
                if (ow == null) {
                    ow = oLevelWeightForGrade(rawGrade);
                }
                oLevelWeight = oLevelWeight.add(ow);
            }
            // Rule 7: combined weight
            java.math.BigDecimal combined = aLevelWeight.add(oLevelWeight);
            // Rule 8: scheme adjustments (only apply adjustments matching the applicant's scheme or gender)
            java.math.BigDecimal schemeAdj = java.math.BigDecimal.ZERO;
            String applicantScheme = application.getSpecialSchemeCategory() == null ? "" : application.getSpecialSchemeCategory().trim().toUpperCase(java.util.Locale.ROOT);
            String applicantGender = application.getGender() == null ? "" : application.getGender().trim().toUpperCase(java.util.Locale.ROOT);
            for (java.util.Map.Entry<String, java.math.BigDecimal> adj : criteria.getSchemeAdjustments().entrySet()) {
                String key = adj.getKey() == null ? "" : adj.getKey().trim().toUpperCase(java.util.Locale.ROOT);
                boolean matchesScheme = !applicantScheme.isEmpty() && key.equals(applicantScheme);
                boolean matchesFemaleAffirmative = "FEMALE".equals(applicantGender)
                    && (key.contains("FEMALE") || key.contains("AFFIRMATIVE"));
                if (matchesScheme || matchesFemaleAffirmative) {
                    schemeAdj = schemeAdj.add(adj.getValue());
                    combined = combined.add(adj.getValue());
                }
            }
            String choiceStatus;
            if (combined.compareTo(criteria.getMinimumScore()) >= 0) {
                eligible = true;
                choiceStatus = "ELIGIBLE";
            } else if (combined.compareTo(criteria.getBorderlineScore()) >= 0) {
                borderline = true;
                choiceStatus = "BORDERLINE";
            } else {
                choiceStatus = "INELIGIBLE";
            }
            saveChoiceEvaluation(application, choice, institutionId, choiceStatus, combined,
                "ELIGIBLE", "ELIGIBLE", true, aLevelWeight, oLevelWeight, schemeAdj,
                criteria.getVersion(), "Evaluated under v" + criteria.getVersion(), evaluationCache);
            if (combined.compareTo(highestScore) > 0) highestScore = combined;
        }
        String status = eligible ? "ELIGIBLE" : borderline ? "BORDERLINE" : "INELIGIBLE";
        application.setUceStatus(uceMet ? "ELIGIBLE" : "INELIGIBLE");
        application.setUaceStatus(uaceMet ? "ELIGIBLE" : "INELIGIBLE");
        application.setEligibility(highestScore, status);
    }

    private java.util.Map<UUID, AdmissionEligibilityCriteria> activeApprovedCriteriaByProgramme(
        UUID institutionId, String intake, String scheme, LocalDate today) {
        java.util.Map<UUID, AdmissionEligibilityCriteria> active = new java.util.LinkedHashMap<>();
        eligibilityCriteria
            .findAllByInstitutionIdAndIntakeAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
                institutionId, intake, scheme)
            .stream().filter(criteria -> isEffective(criteria, today))
            .forEach(criteria -> active.putIfAbsent(criteria.getProgrammeId(), criteria));
        return active;
    }

    private boolean isEffective(AdmissionEligibilityCriteria criteria, LocalDate date) {
        return (criteria.getEffectiveFrom() == null || !date.isBefore(criteria.getEffectiveFrom()))
            && (criteria.getEffectiveTo() == null || !date.isAfter(criteria.getEffectiveTo()));
    }

    private void saveNonUaceEvaluations(AdmissionApplication application, UUID institutionId,
                                       java.util.Map<UUID, AdmissionEligibilityCriteria> criteriaByProgramme,
                                       String baseNote,
                                       java.util.Map<UUID, ApplicationEvaluation> evaluationCache) {
        for (AdmissionProgrammeChoice choice : application.getChoices()) {
            AdmissionEligibilityCriteria criteria = criteriaByProgramme.get(choice.getProgramme().getId());
            String summary = baseNote;
            if (criteria != null && criteria.getRequirementNotes() != null) {
                summary += ". Approved requirements: " + criteria.getRequirementNotes();
            }
            saveChoiceEvaluation(application, choice, institutionId, application.getEligibilityStatus(),
                application.getEligibilityScore(), application.getUceStatus(), application.getUaceStatus(),
                false, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                criteria == null ? null : criteria.getVersion(), summary, evaluationCache);
        }
    }

    private void saveChoiceEvaluation(AdmissionApplication application, AdmissionProgrammeChoice choice, UUID institutionId,
                                      String eligibilityStatus, java.math.BigDecimal score, String uceStatus, String uaceStatus,
                                      boolean essentialsMet, java.math.BigDecimal aLevelWeight, java.math.BigDecimal oLevelWeight,
                                      java.math.BigDecimal schemeAdjustment, Integer criteriaVersion, String summaryNote,
                                      java.util.Map<UUID, ApplicationEvaluation> evaluationCache) {
        if (applicationEvaluations == null || application.getId() == null || choice.getId() == null) return;
        ApplicationEvaluation eval = evaluationCache.get(choice.getId());
        if (eval == null) {
            eval = new ApplicationEvaluation(application.getId(), choice.getId(),
                choice.getProgramme().getName(), application.getAdmissionRoute());
            eval.assignInstitutionId(institutionId);
        }
        eval.recordOutcome(eligibilityStatus, score, uceStatus, uaceStatus, essentialsMet,
            aLevelWeight, oLevelWeight, schemeAdjustment, criteriaVersion, summaryNote);
        applicationEvaluations.save(eval);
        evaluationCache.put(choice.getId(), eval);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationEvaluationResponse> applicationEvaluations(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (applicationEvaluations == null) return List.of();
        return applicationEvaluations.findAllByInstitutionIdAndApplicationIdOrderByEvaluatedAtDesc(institutionId, applicationId)
            .stream().map(e -> new AdmissionsDtos.ApplicationEvaluationResponse(
                e.getId(), e.getProgrammeChoiceId(), e.getProgrammeName(), e.getAdmissionScheme(),
                e.getEligibilityStatus(), e.getScore(), e.getUceStatus(), e.getUaceStatus(),
                e.isEssentialsMet(), e.getALevelWeight(), e.getOLevelWeight(), e.getSchemeAdjustment(),
                e.getCriteriaVersion(), e.getSummaryNote(), e.getEvaluatedAt(), e.getProgrammeRank(),
                e.getSelectionStatus()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ResearchProposalResponse> researchProposals(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (researchProposals == null) return List.of();
        return researchProposals.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(p -> new AdmissionsDtos.ResearchProposalResponse(
                p.getId(), p.getApplicationId(), p.getTitle(), p.getResearchArea(),
                p.getConceptSummary(), p.getStatus(), p.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.ResearchProposalResponse saveResearchProposal(UUID applicationId, AdmissionsDtos.ResearchProposalRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        ResearchProposal proposal = new ResearchProposal(applicationId, req.title().trim());
        proposal.setResearchArea(trimToNull(req.researchArea()));
        proposal.setConceptSummary(trimToNull(req.conceptSummary()));
        if (req.status() != null && !req.status().isBlank()) proposal.setStatus(req.status().trim().toUpperCase(java.util.Locale.ROOT));
        proposal.assignInstitutionId(institutionId);
        researchProposals.save(proposal);
        app.record("Research proposal recorded: " + proposal.getTitle(), "STAFF", actorId(actorEmail));
        applications.save(app);
        return new AdmissionsDtos.ResearchProposalResponse(
            proposal.getId(), proposal.getApplicationId(), proposal.getTitle(), proposal.getResearchArea(),
            proposal.getConceptSummary(), proposal.getStatus(), proposal.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.SupervisorProfileResponse> supervisorProfiles() {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (supervisorProfiles == null) return List.of();
        return supervisorProfiles.findByInstitutionId(institutionId).stream()
            .map(s -> new AdmissionsDtos.SupervisorProfileResponse(s.getId(), s.getStaffId(), s.getName(), s.getResearchInterests(), s.getMaxStudents()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.SupervisorAssignmentResponse> supervisorAssignments(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (supervisorAssignments == null) return List.of();
        java.util.Map<UUID, String> names = supervisorProfiles == null ? java.util.Map.of()
            : supervisorProfiles.findByInstitutionId(institutionId).stream()
                .collect(java.util.stream.Collectors.toMap(SupervisorProfile::getId, SupervisorProfile::getName));
        return supervisorAssignments.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(a -> new AdmissionsDtos.SupervisorAssignmentResponse(
                a.getId(), a.getApplicationId(), a.getSupervisorId(),
                names.getOrDefault(a.getSupervisorId(), "Supervisor"), a.getStatus(), a.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.SupervisorAssignmentResponse assignSupervisor(UUID applicationId, AdmissionsDtos.SupervisorAssignmentRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        SupervisorProfile supervisor = supervisorProfiles.findByIdAndInstitutionId(req.supervisorId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supervisor profile not found"));
        SupervisorAssignment assignment = new SupervisorAssignment(applicationId, supervisor.getId());
        if (req.status() != null && !req.status().isBlank()) assignment.setStatus(req.status().trim().toUpperCase(java.util.Locale.ROOT));
        assignment.assignInstitutionId(institutionId);
        supervisorAssignments.save(assignment);
        app.record("Supervisor assigned: " + supervisor.getName(), "STAFF", actorId(actorEmail));
        applications.save(app);
        return new AdmissionsDtos.SupervisorAssignmentResponse(
            assignment.getId(), assignment.getApplicationId(), assignment.getSupervisorId(),
            supervisor.getName(), assignment.getStatus(), assignment.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.HigherDegreesReviewResponse> higherDegreesReviews(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (higherDegreesReviews == null) return List.of();
        return higherDegreesReviews.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(r -> new AdmissionsDtos.HigherDegreesReviewResponse(
                r.getId(), r.getApplicationId(), r.getCommittee(), r.getDecision(), r.getComments(), r.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.HigherDegreesReviewResponse addHigherDegreesReview(UUID applicationId, AdmissionsDtos.HigherDegreesReviewRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        HigherDegreesReview review = new HigherDegreesReview(applicationId, req.committee().trim());
        review.setDecision(req.decision().trim().toUpperCase(java.util.Locale.ROOT));
        review.setComments(trimToNull(req.comments()));
        review.assignInstitutionId(institutionId);
        higherDegreesReviews.save(review);
        app.record("Higher Degrees Committee (" + review.getCommittee() + "): " + review.getDecision(), "STAFF", actorId(actorEmail));
        applications.save(app);
        return new AdmissionsDtos.HigherDegreesReviewResponse(
            review.getId(), review.getApplicationId(), review.getCommittee(), review.getDecision(), review.getComments(), review.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationAppealResponse> applicationAppeals(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (applicationAppeals == null) return List.of();
        return applicationAppeals.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(a -> new AdmissionsDtos.ApplicationAppealResponse(a.getId(), a.getApplicationId(), a.getReason(), a.getStatus(), a.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationAppealResponse saveApplicationAppeal(UUID applicationId, AdmissionsDtos.ApplicationAppealRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        if (applicationAppeals == null) {
            throw new IllegalStateException("Appeals are not currently available");
        }
        ApplicationAppeal appeal = new ApplicationAppeal(applicationId, req.reason().trim());
        if (req.status() != null && !req.status().isBlank()) appeal.setStatus(req.status().trim().toUpperCase(java.util.Locale.ROOT));
        appeal.assignInstitutionId(institutionId);
        applicationAppeals.save(appeal);
        app.record("Application appeal recorded (" + appeal.getStatus() + ")", "STAFF", actorId(actorEmail));
        applications.save(app);
        auditService.record(actorId(actorEmail), "APPEAL_UPDATED", "ADMISSION_APPLICATION",
            applicationId.toString(), appeal.getStatus());
        queueApplicantEmailSafely(institutionId, app,
            "Appeal status update — " + app.getReference(),
            "Your appeal for application " + app.getReference() + " has been updated to status: " + appeal.getStatus()
                + ".\n\nDetails: " + appeal.getReason());
        return new AdmissionsDtos.ApplicationAppealResponse(appeal.getId(), appeal.getApplicationId(), appeal.getReason(), appeal.getStatus(), appeal.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ApplicationDefermentResponse> applicationDeferments(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (applicationDeferments == null) return List.of();
        return applicationDeferments.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(d -> new AdmissionsDtos.ApplicationDefermentResponse(d.getId(), d.getApplicationId(), d.getReason(), d.getStatus(), d.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationDefermentResponse saveApplicationDeferment(UUID applicationId, AdmissionsDtos.ApplicationDefermentRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        if (applicationDeferments == null) {
            throw new IllegalStateException("Deferment requests are not currently available");
        }
        ApplicationDeferment deferment = new ApplicationDeferment(applicationId, req.reason().trim());
        if (req.status() != null && !req.status().isBlank()) deferment.setStatus(req.status().trim().toUpperCase(java.util.Locale.ROOT));
        deferment.assignInstitutionId(institutionId);
        applicationDeferments.save(deferment);
        app.record("Application deferment recorded (" + deferment.getStatus() + ")", "STAFF", actorId(actorEmail));
        applications.save(app);
        auditService.record(actorId(actorEmail), "DEFERMENT_UPDATED", "ADMISSION_APPLICATION",
            applicationId.toString(), deferment.getStatus());
        queueApplicantEmailSafely(institutionId, app,
            "Deferment request update — " + app.getReference(),
            "Your deferment request for application " + app.getReference() + " has been updated to status: " + deferment.getStatus()
                + ".\n\nDetails: " + deferment.getReason());
        return new AdmissionsDtos.ApplicationDefermentResponse(deferment.getId(), deferment.getApplicationId(), deferment.getReason(), deferment.getStatus(), deferment.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.StaffStudyResponse> staffStudyApplications(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        findApplication(applicationId);
        if (staffStudyApplications == null) return List.of();
        return staffStudyApplications.findByInstitutionIdAndApplicationId(institutionId, applicationId).stream()
            .map(s -> new AdmissionsDtos.StaffStudyResponse(
                s.getId(), s.getApplicationId(), s.getStaffNumber(), s.getJobTitle(),
                s.getDepartment(), s.isRequestsStudyLeave(), s.isRequestsFinancialSupport(),
                s.getStatus(), s.getCreatedAt()))
            .toList();
    }

    @Transactional
    public AdmissionsDtos.StaffStudyResponse saveStaffStudyApplication(
            UUID applicationId, AdmissionsDtos.StaffStudyRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        assertApplicationInScope(app);
        StaffStudyApplication study = new StaffStudyApplication(applicationId);
        study.setStaffNumber(req.staffNumber().trim());
        study.setJobTitle(req.jobTitle().trim());
        study.setDepartment(req.department().trim());
        study.setRequestsStudyLeave(req.requestsStudyLeave());
        study.setRequestsFinancialSupport(req.requestsFinancialSupport());
        study.setStatus("SUBMITTED");
        study.assignInstitutionId(institutionId);
        staffStudyApplications.save(study);
        app.record("Staff study details recorded (" + study.getStaffNumber() + " · " + study.getDepartment() + ")",
            "STAFF", actorId(actorEmail));
        applications.save(app);
        return new AdmissionsDtos.StaffStudyResponse(
            study.getId(), study.getApplicationId(), study.getStaffNumber(), study.getJobTitle(),
            study.getDepartment(), study.isRequestsStudyLeave(), study.isRequestsFinancialSupport(),
            study.getStatus(), study.getCreatedAt());
    }

    @Transactional
    public AdmissionsDtos.StaffStudyResponse decideStaffStudyApplication(
            UUID applicationId, UUID staffStudyId, AdmissionsDtos.StaffStudyDecisionRequest req, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = findApplication(applicationId);
        assertApplicationInScope(app);
        StaffStudyApplication study = staffStudyApplications.findById(staffStudyId)
            .filter(s -> institutionId.equals(s.getInstitutionId()) && applicationId.equals(s.getApplicationId()))
            .orElseThrow(() -> new IllegalArgumentException("Staff study application record not found"));
        String nextStatus = req.status().trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("HOD_RECOMMENDED", "HR_APPROVED", "FINANCE_APPROVED", "REJECTED").contains(nextStatus)) {
            throw new IllegalArgumentException("Invalid staff study decision status");
        }
        study.setStatus(nextStatus);
        staffStudyApplications.save(study);
        String note = trimToNull(req.note());
        app.record("Staff study status updated to " + nextStatus + (note == null ? "" : ": " + note),
            "STAFF", actorId(actorEmail));
        applications.save(app);
        return new AdmissionsDtos.StaffStudyResponse(
            study.getId(), study.getApplicationId(), study.getStaffNumber(), study.getJobTitle(),
            study.getDepartment(), study.isRequestsStudyLeave(), study.isRequestsFinancialSupport(),
            study.getStatus(), study.getCreatedAt());
    }

    private java.math.BigDecimal gradePoints(String grade) {
        if (grade == null) return null;
        String normalized = grade.trim().toUpperCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "A+", "A", "DISTINCTION" -> new java.math.BigDecimal("6");
            case "A-", "B+", "B", "MERIT" -> new java.math.BigDecimal("5");
            case "B-", "C+", "C", "CREDIT" -> new java.math.BigDecimal("4");
            case "C-", "D+", "D" -> new java.math.BigDecimal("3");
            case "D-", "E", "PASS" -> new java.math.BigDecimal("2");
            case "O" -> java.math.BigDecimal.ONE;
            case "F", "FAIL" -> java.math.BigDecimal.ZERO;
            default -> numericGradePoints(normalized);
        };
    }

    private java.math.BigDecimal oLevelWeightForGrade(String rawGrade) {
        if (rawGrade == null || rawGrade.isBlank()) return java.math.BigDecimal.ZERO;
        String clean = rawGrade.replaceAll("^[DCFP]", "");
        try {
            int numeric = Integer.parseInt(clean);
            if (numeric >= 1 && numeric <= 2) return new java.math.BigDecimal("0.3");
            if (numeric >= 3 && numeric <= 6) return new java.math.BigDecimal("0.2");
            if (numeric >= 7 && numeric <= 8) return new java.math.BigDecimal("0.1");
            return java.math.BigDecimal.ZERO;
        } catch (NumberFormatException ignored) {
            java.math.BigDecimal gp = gradePoints(rawGrade);
            if (gp == null) return java.math.BigDecimal.ZERO;
            int points = gp.intValue();
            if (points >= 5) return new java.math.BigDecimal("0.3");
            if (points >= 3) return new java.math.BigDecimal("0.2");
            if (points >= 1) return new java.math.BigDecimal("0.1");
            return java.math.BigDecimal.ZERO;
        }
    }

    private java.math.BigDecimal numericGradePoints(String grade) {
        try {
            java.math.BigDecimal numeric = new java.math.BigDecimal(grade);
            if (numeric.signum() < 0 || numeric.compareTo(new java.math.BigDecimal("100")) > 0) return null;
            return new java.math.BigDecimal(7).subtract(numeric).max(java.math.BigDecimal.ZERO);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void attachAdmissionLetter(AdmissionApplication application) {
        if (application.getStage() != AdmissionStage.ACCEPTED || application.getOfferedChoice() == null) return;
        String verificationCode = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        application.setAdmissionLetterVerificationCode(verificationCode);
        String programmeName = application.getOfferedChoice().getProgramme().getName();
        List<String> documentStatuses = admissionDocumentStatusLines(application);
        List<String> lines = new java.util.ArrayList<>(List.of(
            "Dear " + application.getFirstName() + " " + application.getLastName() + ",",
            "PROVISIONAL ADMISSION LETTER",
            "We are pleased to offer you provisional admission to " + programmeName + ".",
            "Intake: " + application.getIntake(),
            "Offer response deadline: " + application.getOfferExpiresOn(),
            "Offer status: " + application.getStage().name().replace('_', ' '),
            "Offer type: " + (application.isOfferConditional() ? "Conditional" : "Unconditional")
        ));
        if (application.isOfferConditional() && application.getOfferConditions() != null) {
            lines.add("Conditions: " + application.getOfferConditions());
        }
        lines.add("Application document status:");
        lines.addAll(documentStatuses);
        lines.add("Verification code: " + verificationCode);
        byte[] verificationQr = qrCodeRendering == null ? null : qrCodeRendering.qrPng(verificationCode, 240);
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = documentTemplates
            .findFirstByInstitutionIdAndTemplateKeyAndStatusOrderByVersionDesc(
                institutionId, "ADMISSION_LETTER", "PUBLISHED").orElse(null);
        byte[] pdf;
        if (template != null) {
            pdf = documentGeneration.renderPdfWithVariables(template, application.getReference(),
                java.util.Map.ofEntries(
                    java.util.Map.entry("studentName", application.getFirstName() + " " + application.getLastName()),
                    java.util.Map.entry("studentNumber", application.getReference()),
                    java.util.Map.entry("issuedDate", localToday(institutionId).toString()),
                    java.util.Map.entry("documentReference", application.getReference()),
                    java.util.Map.entry("programmeName", programmeName),
                    java.util.Map.entry("intake", application.getIntake()),
                    java.util.Map.entry("offerExpiresOn", String.valueOf(application.getOfferExpiresOn())),
                    java.util.Map.entry("conditions", application.getOfferConditions() == null ? "" : application.getOfferConditions()),
                    java.util.Map.entry("verificationCode", verificationCode),
                    java.util.Map.entry("offerStatus", application.getStage().name().replace('_', ' ')),
                    java.util.Map.entry("documentTitle", "PROVISIONAL ADMISSION LETTER"),
                    java.util.Map.entry("offerDetails", String.join("\n", List.of(
                        "Programme: " + programmeName,
                        "Intake: " + application.getIntake(),
                        "Offer status: " + application.getStage().name().replace('_', ' '),
                        "Offer type: " + (application.isOfferConditional() ? "Conditional" : "Unconditional"),
                        "Response deadline: " + application.getOfferExpiresOn(),
                        application.isOfferConditional() && application.getOfferConditions() != null
                            ? "Conditions: " + application.getOfferConditions() : "",
                        "Verification code: " + verificationCode))),
                    java.util.Map.entry("documentStatuses", String.join("\n", documentStatuses))),
                verificationQr);
        } else {
            lines.add("Verify this letter using code " + verificationCode);
            Institution institution = institutions == null ? null : institutions.findById(institutionId).orElse(null);
            pdf = documentGeneration.renderPlainInstitutionalPdf(
                institution == null ? "Institution" : institution.getName(),
                institution == null ? null : institution.getAddress(),
                "OFFICE OF THE ACADEMIC REGISTRAR - ADMISSIONS",
                "PROVISIONAL ADMISSION LETTER", application.getReference(), lines, "Admissions Registrar",
                "Verify this letter using code " + verificationCode, verificationQr, null);
        }
        DocumentStorageService.StoredDocument stored = documentStorage.storePdfWithLocalFallback(
            application.getReference() + "-provisional-admission-letter.pdf", pdf);
        AdmissionDocument letter = application.getDocuments().stream()
            .filter(this::isAdmissionLetterDocument).findFirst()
            .orElseGet(() -> application.addDocument("Admission letter", false));
        String oldStorageKey = letter.getStorageKey();
        String oldPublicId = letter.getCloudinaryPublicId();
        String oldResourceType = letter.getCloudinaryResourceType();
        letter.attach(stored.fileName(), stored.key(), stored.secureUrl(), stored.publicId(), stored.resourceType(),
            stored.format(), stored.version(), stored.contentType(), stored.size());
        if (oldStorageKey != null) documentStorage.delete(oldStorageKey, oldPublicId, oldResourceType);
    }

    private List<String> admissionDocumentStatusLines(AdmissionApplication application) {
        List<String> statuses = application.getDocuments().stream()
            .filter(document -> !isAdmissionLetterDocument(document))
            .map(document -> document.getName() + ": " + document.getStatus().name().replace('_', ' '))
            .toList();
        return statuses.isEmpty() ? List.of("No application documents recorded") : statuses;
    }

    private boolean isAdmissionLetterDocument(AdmissionDocument document) {
        return "Admission letter".equalsIgnoreCase(document.getName().trim());
    }

    private void refreshAdmissionLetterForDocumentChange(AdmissionApplication application, AdmissionDocument changedDocument) {
        if (application.getStage() == AdmissionStage.ACCEPTED && !isAdmissionLetterDocument(changedDocument)) {
            attachAdmissionLetter(application);
        }
    }

    private void requireAcceptedOffer(AdmissionApplication application) {
        if (application.getStage() != AdmissionStage.ACCEPTED || application.getOfferedChoice() == null) {
            throw new IllegalArgumentException("The provisional admission letter is available only after the offer is accepted");
        }
    }

    private void requireAdmissionLetterAccepted(AdmissionApplication application, AdmissionDocument document) {
        if (isAdmissionLetterDocument(document)) requireAcceptedOffer(application);
    }

    private DocumentStorageService.StoredFile ensureAdmissionLetterFile(AdmissionApplication application) {
        requireAcceptedOffer(application);
        AdmissionDocument letter = application.getDocuments().stream()
            .filter(this::isAdmissionLetterDocument).findFirst().orElse(null);
        var letterUpdatedAt = letter == null ? null : letter.getUpdatedAt();
        boolean sourceDocumentsChanged = letterUpdatedAt != null && application.getDocuments().stream()
            .filter(document -> !isAdmissionLetterDocument(document))
            .anyMatch(document -> document.getUpdatedAt().isAfter(letterUpdatedAt));
        if (letter == null || letter.getStorageKey() == null || sourceDocumentsChanged) {
            attachAdmissionLetter(application);
            applications.save(application);
            letter = application.getDocuments().stream().filter(this::isAdmissionLetterDocument).findFirst().orElse(null);
        }
        if (letter == null) throw new IllegalArgumentException("Provisional admission letter is not available");
        return storedFile(letter);
    }

    private DocumentStorageService.StoredFile storedFile(AdmissionDocument document) {
        if (document.getStorageKey() == null) throw new IllegalArgumentException("No file is attached to this document");
        byte[] content = documentStorage.retrieve(document.getStorageKey(), document.getCloudinaryPublicId(),
            document.getCloudinaryResourceType(), document.getCloudinaryFormat(), document.getCloudinaryVersion());
        return new DocumentStorageService.StoredFile(content, document.getFileName(), document.getContentType());
    }

    private void promoteWaitlisted(UUID programmeId, String intake) {
        if (programmeId == null) return;
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionIntake capacityIntake = intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, intake).orElse(null);
        if (capacityIntake != null) {
            AdmissionIntakeCapacity capacity = capacityIntake.getProgrammeCapacities().stream()
                .filter(item -> item.getProgramme().getId().equals(programmeId)).findFirst().orElse(null);
            if (capacity != null) {
                long occupied = applications.countOccupiedSeats(institutionId, intake, programmeId);
                if (occupied >= capacity.getSeatCapacity()) return;
            }
        }
        List<AdmissionApplication> allWaitlisted = applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(application -> application.getIntake().equalsIgnoreCase(intake))
            .filter(application -> application.getStage() == AdmissionStage.WAITLISTED)
            .toList();
        allWaitlisted.forEach(application -> evaluateEligibility(application, institutionId));
        applications.saveAll(allWaitlisted);
        AdmissionApplication candidate = allWaitlisted.stream()
            .filter(application -> application.getChoices().stream()
                .anyMatch(choice -> choice.getProgramme().getId().equals(programmeId)))
            .filter(application -> !"INELIGIBLE".equals(application.getEligibilityStatus()))
            .filter(application -> !application.isDuplicateFlagged())
            .filter(AdmissionApplication::isApplicationFeeVerified)
            .sorted(java.util.Comparator.comparing(AdmissionApplication::getEligibilityScore,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                .thenComparing(AdmissionApplication::getCreatedAt))
            .findFirst().orElse(null);
        if (candidate == null) return;
        AdmissionProgrammeChoice choice = candidate.getChoices().stream()
            .filter(item -> item.getProgramme().getId().equals(programmeId)).findFirst().orElseThrow();
        candidate.issueOffer(choice, localToday(institutionId).plusDays(7), false, null);
        candidate.record("Promoted from the waitlist after a place became available", "SYSTEM", null);
        applications.save(candidate);
        sendOfferNotice(candidate, "Provisional admission offer issued — " + candidate.getReference(),
            provisionalAdmissionEmailBody(candidate, false));
    }

    private boolean sendOfferNotice(AdmissionApplication application, String subject, String body) {
        try {
            notifications.create(new NotificationDtos.CreateRequest(null, application.getEmail(), null,
                List.of(NotificationChannel.EMAIL), java.util.Map.of(), null, subject, body));
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private boolean submitApprovalIfConfigured(AdmissionApplication application, String workflowCode,
                                               String entityType, String title) {
        if (approvalEngine == null) return false;
        if (approvalInstances != null && approvalInstances
                .findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
                    TenantContext.requireInstitutionId(), entityType, application.getId().toString())
                .isPresent()) {
            return false;
        }
        try {
            UUID unitId = application.getOfferedChoice() != null
                ? application.getOfferedChoice().getProgramme().getDepartmentId()
                : application.getChoices().stream()
                    .sorted(Comparator.comparingInt(AdmissionProgrammeChoice::getPriority))
                    .map(c -> c.getProgramme().getDepartmentId())
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            com.server.TIMS.governance.api.GovernanceDtos.ApprovalSubmitRequest req =
                new com.server.TIMS.governance.api.GovernanceDtos.ApprovalSubmitRequest(
                    workflowCode, entityType, application.getId().toString(), unitId,
                    title, application.getReference());
            if (requiresNewTemplate != null) {
                return requiresNewTemplate.execute(status -> {
                    try {
                        approvalEngine.submit(req);
                        return true;
                    } catch (Exception exception) {
                        // Approval submission is best-effort: any failure here must not
                        // mark the outer transaction rollback-only or block the offer.
                        return false;
                    }
                });
            }
            approvalEngine.submit(req);
            return true;
        } catch (Exception exception) {
            // Never propagate: rollback-only marking would surface as
            // UnexpectedRollbackException and corrupt the outer transaction.
            return false;
        }
    }

    private void trySubmitApprovalEngine(AdmissionApplication application, String workflowCode, String title) {
        submitApprovalIfConfigured(application, workflowCode, "ADMISSION_REVIEW", title);
    }

    private void requireEngineDecision(String entityType, UUID entityId, String requiredStatus) {
        if (approvalInstances == null) return;
        var instance = approvalInstances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
            TenantContext.requireInstitutionId(), entityType, entityId.toString()).orElse(null);
        if (instance == null) return;
        if (!requiredStatus.equals(instance.getStatus())) {
            throw new IllegalArgumentException("Complete the configured approval-engine workflow before continuing");
        }
    }

    private String normalizePhone(String phone) {
        return phone.trim().replaceAll("[\\s()-]", "");
    }

    private AdmissionApplication documentApplication(AdmissionDocument document) {
        return findApplication(document.getApplicationId());
    }

    private void verifyApplicantToken(AdmissionApplication application, String token) {
        if (token == null || token.isBlank()) throw new AccessDeniedException("Applicant access token is required");
        if (applicantAccountService != null && applicantAccountService.ownsApplication(application, token)) return;
        verifyLegacyApplicantToken(application, token);
    }

    private void verifyLegacyApplicantToken(AdmissionApplication application, String token) {
        if (token == null || token.isBlank()
            || !MessageDigest.isEqual(application.getApplicantTokenHash().getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                hashToken(token).getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
            throw new AccessDeniedException("Application reference or access token is invalid");
        }
    }

    private String createToken() {
        byte[] value = new byte[32];
        RANDOM.nextBytes(value);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String createReference() {
        String reference;
        do {
            byte[] random = new byte[6];
            RANDOM.nextBytes(random);
            reference = "APP-" + localToday(TenantContext.requireInstitutionId()).getYear() + "-" + HexFormat.of().formatHex(random).toUpperCase();
        } while (applications.existsByInstitutionIdAndReference(TenantContext.requireInstitutionId(), reference));
        return reference;
    }

    private LocalDate localToday(UUID institutionId) {
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is missing"));
        return LocalDate.now(ZoneId.of(institution.getTimezone()));
    }

    private UUID actorId(String email) {
        return users.findByEmailIgnoreCase(email).map(UserAccount::getId).orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String noteOrDefault(String note, String fallback) {
        return note == null || note.isBlank() ? fallback : note.trim();
    }

    private void addIntakeCapacities(AdmissionIntake intake, List<AdmissionsDtos.IntakeCapacityRequest> capacities) {
        List<UUID> programmeIds = capacities.stream().map(AdmissionsDtos.IntakeCapacityRequest::programmeId).toList();
        if (programmeIds.stream().distinct().count() != programmeIds.size()) {
            throw new IllegalArgumentException("A programme can only have one capacity entry per intake");
        }
        for (AdmissionsDtos.IntakeCapacityRequest capacity : capacities) {
            Programme programme = programmes.findByIdAndInstitutionId(capacity.programmeId(), TenantContext.requireInstitutionId()).filter(Programme::isActive)
                .orElseThrow(() -> new IllegalArgumentException("A capacity programme is not available"));
            intake.addProgrammeCapacity(programme, capacity.seatCapacity());
        }
    }

    private List<AdmissionStage> reviewTransitions(AdmissionStage stage) {
        return switch (stage) {
            case SUBMITTED -> List.of(AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW, AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.REJECTED);
            case SCREENING -> List.of(AdmissionStage.FACULTY_REVIEW, AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.REJECTED);
            case FACULTY_REVIEW -> List.of(AdmissionStage.APPROVED, AdmissionStage.WAITLISTED, AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.REJECTED);
            case DOCUMENTS_PENDING -> List.of(AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW, AdmissionStage.REJECTED);
            default -> List.of();
        };
    }

    private AdmissionsDtos.ApplicationResponse toResponse(AdmissionApplication application) {
        return new AdmissionsDtos.ApplicationResponse(
            application.getId(), application.getReference(), application.getFirstName(), application.getMiddleName(),
            application.getLastName(), application.getEmail(), application.getPhone(), application.getDateOfBirth(),
            application.getGender(), application.getNationality(), application.getDistrict(), application.getLocation(),
            application.getKinFirstName(), application.getKinMiddleName(), application.getKinLastName(),
            application.getKinRelationship(), application.getKinPhone(), application.getKinEmail(),
            application.getPreviousInstitution(), application.getQualification(), application.getCompletionYear(),
            application.getIntake(), application.getStudyMode(), application.getStage(), application.isIdentityVerified(),
            application.isFeesCleared(), application.isApplicationFeeVerified(), application.isDuplicateFlagged(),
            application.getEligibilityScore(),
            application.getEligibilityStatus(), application.getUceStatus(), application.getUaceStatus(),
            application.getAdmissionRoute(), application.getDiplomaInstitution(), application.getDiplomaTitle(),
            application.getDiplomaClassification(), application.getDiplomaCompletionYear(),
            application.getHecInstitution(), application.getHecTitle(), application.getHecClassification(),
            application.getHecCompletionYear(), application.getMatureExamBody(), application.getMatureExamYear(),
            application.getMatureExamScore(), application.getMaturePassMark(), application.getIntlCountry(),
            application.getIntlQualificationSystem(), application.getIntlQualificationName(),
            application.getIntlAwardingBody(), application.getIntlExaminationYear(), application.getDegreeUniversity(),
            application.getDegreeTitle(), application.getDegreeField(), application.getDegreeGraduationYear(),
            application.getDegreeClassification(), application.getSpecialSchemeCategory(), application.getMastersUniversity(),
            application.getMastersDegreeTitle(), application.getMastersField(), application.getMastersGraduationYear(),
            application.getMastersClassification(), application.getMastersCgpa(), application.getPhdPreviousDegree(),
            application.getPhdResearchTitle(), application.getPhdResearchArea(), application.getPhdConceptSummary(),
            application.getSelectionStatus(), application.getProgrammeRank(),
            application.isOfferConditional(), application.getOfferConditions(),
            application.getPersonId(), application.getStudentId(),
            application.getOfferedChoice() == null ? null : application.getOfferedChoice().getId(),
            application.getOfferExpiresOn(), application.getCreatedAt(), application.getUpdatedAt(),
            application.getChoices().stream().sorted(java.util.Comparator.comparingInt(AdmissionProgrammeChoice::getPriority))
                .map(choice -> new AdmissionsDtos.ProgrammeChoiceResponse(choice.getId(), choice.getProgramme().getId(),
                    choice.getProgramme().getCode(), choice.getProgramme().getName(), choice.getProgramme().getFaculty(),
                    choice.getProgramme().getDurationYears(), choice.getPriority())).toList(),
            application.getAcademicResults().stream().map(result -> new AdmissionsDtos.AcademicResultResponse(
                result.getSubject(), result.getGrade(), result.getExaminationBody())).toList(),
            application.getEducationRecords().stream().map(record -> new AdmissionsDtos.EducationRecordResponse(
                record.getLevel(), record.getSchoolName(), record.getCentreNumber(), record.getCandidateNumber(),
                record.getCompletionYear(), record.getAcademicResults().stream().map(result ->
                    new AdmissionsDtos.AcademicResultResponse(result.getSubject(), result.getGrade(),
                        result.getExaminationBody())).toList())).toList(),
            application.getDocuments().stream()
                .filter(document -> application.getStage() == AdmissionStage.ACCEPTED
                    || !isAdmissionLetterDocument(document))
                .map(this::toDocumentResponse).toList(),
            application.getHistory().stream().sorted(java.util.Comparator.comparing(AdmissionHistoryEntry::getOccurredAt))
                .map(event -> new AdmissionsDtos.HistoryResponse(event.getMessage(), AdmissionStage.valueOf(event.getStage()),
                    event.getActorType(), event.getActorUserId(), event.getOccurredAt())).toList(),
            application.hasDisability(), application.getDisabilityDetails(),
            application.getApplicationFeeAmount(), application.getApplicationFeeCurrency(),
            application.getApplicantProfileConfirmedAt()
        );
    }

    private List<AdmissionAcademicResult> eligibilityAcademicResults(AdmissionApplication application) {
        return java.util.stream.Stream.concat(application.getAcademicResults().stream(),
            application.getEducationRecords().stream().filter(record -> "UACE".equals(record.getLevel()))
                .flatMap(record -> record.getAcademicResults().stream()))
            .toList();
    }

    private long distinctGradedSubjectCount(AdmissionApplication application) {
        return java.util.stream.Stream.concat(application.getAcademicResults().stream(),
                application.getEducationRecords().stream().flatMap(record -> record.getAcademicResults().stream()))
            .filter(result -> result.getSubject() != null && !result.getSubject().isBlank()
                && gradePoints(result.getGrade()) != null)
            .map(result -> result.getSubject().trim().toUpperCase(java.util.Locale.ROOT))
            .distinct()
            .count();
    }

    private AdmissionsDtos.DocumentResponse toDocumentResponse(AdmissionDocument document) {
        return new AdmissionsDtos.DocumentResponse(document.getId(), document.getName(), document.getStatus(),
            document.isRequired(), document.getFileName(), document.getFileSize());
    }

    private AdmissionsDtos.IntakeResponse toResponse(AdmissionIntake intake) {
        return new AdmissionsDtos.IntakeResponse(intake.getId(), intake.getName(), intake.getOpensOn(),
            intake.getClosesOn(), intake.isActive(), intake.getApplicationFeeAmount(),
            intake.getAcademicPeriodId(),
            intake.getProgrammeCapacities().stream()
                .map(capacity -> new AdmissionsDtos.IntakeCapacityResponse(capacity.getProgramme().getId(),
                    capacity.getProgramme().getCode(), capacity.getProgramme().getName(), capacity.getSeatCapacity(),
                        applications.countByIntakeAndProgramme(TenantContext.requireInstitutionId(), intake.getName(), capacity.getProgramme().getId())))
                .toList(),
            intake.getCampusId());
    }

    private AcademicPeriod requireAcademicPeriod(UUID academicPeriodId, UUID institutionId) {
        if (academicPeriods == null) throw new IllegalStateException("Academic-period service is unavailable");
        return academicPeriods.findByIdAndInstitutionId(academicPeriodId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
    }
}
