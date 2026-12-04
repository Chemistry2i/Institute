package com.server.TIMS.admissions.application;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.admissions.api.AdmissionsDtos;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionHistoryEntry;
import com.server.TIMS.admissions.domain.AdmissionIntake;
import com.server.TIMS.admissions.domain.AdmissionProgrammeChoice;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.admissions.repository.AdmissionDocumentRepository;
import com.server.TIMS.admissions.repository.AdmissionIntakeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AdmissionsService {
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

    public AdmissionsService(AdmissionApplicationRepository applications, AdmissionDocumentRepository documents,
                             AdmissionIntakeRepository intakes, ProgrammeRepository programmes, StudentRepository students,
                             StudentStatusHistoryRepository studentStatusHistory, UserAccountRepository users,
                             DocumentStorageService documentStorage, AuditService auditService) {
        this.applications = applications;
        this.documents = documents;
        this.intakes = intakes;
        this.programmes = programmes;
        this.students = students;
        this.studentStatusHistory = studentStatusHistory;
        this.users = users;
        this.documentStorage = documentStorage;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.ProgrammeOption> publicProgrammes() {
        return programmes.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream().filter(Programme::isActive)
            .map(programme -> new AdmissionsDtos.ProgrammeOption(programme.getId(), programme.getCode(), programme.getName(), programme.getFaculty()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.IntakeResponse> publicIntakes() {
        LocalDate today = LocalDate.now();
        return intakes.findByInstitutionIdAndActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(
            TenantContext.requireInstitutionId(), today, today)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdmissionsDtos.ApplicationCreatedResponse submit(AdmissionsDtos.ApplicationSubmissionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LocalDate today = LocalDate.now();
        boolean intakeOpen = intakes.findByInstitutionIdAndActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(institutionId, today, today)
            .stream().anyMatch(intake -> intake.getName().equals(request.intake()));
        if (!intakeOpen) throw new IllegalArgumentException("The selected admissions intake is not open");
        if (request.programmeChoices().stream().distinct().count() != request.programmeChoices().size()) {
            throw new IllegalArgumentException("Programme choices must be unique");
        }
        List<Programme> choices = request.programmeChoices().stream().map(id -> programmes.findByIdAndInstitutionId(id, institutionId)
            .filter(Programme::isActive).orElseThrow(() -> new IllegalArgumentException("A selected programme is not available"))).toList();

        String accessToken = createToken();
        AdmissionApplication application = new AdmissionApplication(
            createReference(), hashToken(accessToken), request.firstName().trim(), trimToNull(request.middleName()),
            request.lastName().trim(), request.email().trim().toLowerCase(), request.phone().trim(), request.dateOfBirth(),
            request.gender().trim(), request.nationality().trim(), trimToNull(request.district()), request.location().trim(),
            request.kinFirstName().trim(), trimToNull(request.kinMiddleName()), request.kinLastName().trim(),
            request.kinRelationship().trim(), request.kinPhone().trim(), trimToNull(request.kinEmail()),
            request.previousInstitution().trim(), request.qualification().trim(), request.completionYear(),
            request.intake().trim(), request.studyMode().trim()
        );
        application.assignInstitutionId(institutionId);
        for (int index = 0; index < choices.size(); index++) application.addChoice(choices.get(index), index + 1);
        request.academicResults().forEach(result -> application.addAcademicResult(
            result.subject().trim(), result.grade().trim(), result.examinationBody().trim()));
        REQUIRED_DOCUMENTS.forEach(name -> application.addDocument(name, true));
        application.addDocument("Passport photo", false);
        application.record("Application submitted", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "SUBMIT", "ADMISSION_APPLICATION", application.getId().toString(), "Applicant submitted an application");
        return new AdmissionsDtos.ApplicationCreatedResponse(application.getReference(), accessToken);
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.ApplicationResponse applicantApplication(String reference, String token) {
        AdmissionApplication application = applications.findByReferenceAndInstitutionId(reference, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Application reference or access token is invalid"));
        verifyApplicantToken(application, token);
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
        if (!List.of(AdmissionStage.SUBMITTED, AdmissionStage.SCREENING, AdmissionStage.FACULTY_REVIEW,
            AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.APPROVED).contains(application.getStage())) {
            throw new IllegalArgumentException("Documents cannot be uploaded at this application stage");
        }
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        String previousKey = document.getStorageKey();
        String previousPublicId = document.getCloudinaryPublicId();
        String previousResourceType = document.getCloudinaryResourceType();
        document.attach(stored.fileName(), stored.key(), stored.secureUrl(), stored.publicId(),
            stored.resourceType(), stored.format(), stored.version(), stored.contentType(), stored.size());
        if (previousKey != null) documentStorage.delete(previousKey, previousPublicId, previousResourceType);
        if (application.getStage() != AdmissionStage.DOCUMENTS_PENDING) application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        application.addDocumentEvent("Applicant uploaded " + document.getName(), "APPLICANT", null);
        applications.save(application);
        return toDocumentResponse(document);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse uploadStaffDocument(UUID applicationId, UUID documentId,
                                                                  MultipartFile upload, String actorEmail) {
        AdmissionApplication application = findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        String previousKey = document.getStorageKey();
        String previousPublicId = document.getCloudinaryPublicId();
        String previousResourceType = document.getCloudinaryResourceType();
        document.attach(stored.fileName(), stored.key(), stored.secureUrl(), stored.publicId(),
            stored.resourceType(), stored.format(), stored.version(), stored.contentType(), stored.size());
        if (previousKey != null) documentStorage.delete(previousKey, previousPublicId, previousResourceType);
        if (document.isRequired() && application.getStage() != AdmissionStage.DOCUMENTS_PENDING) {
            application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        }
        application.addDocumentEvent("Admissions staff uploaded " + document.getName(), "STAFF", actorId(actorEmail));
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
        if (application.getOfferExpiresOn() != null && application.getOfferExpiresOn().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("The offer response deadline has passed");
        }
        AdmissionStage next = request.accepted() ? AdmissionStage.ACCEPTED : AdmissionStage.DECLINED;
        application.changeStage(next);
        application.record("Applicant " + (request.accepted() ? "accepted" : "declined") + " the offer", "APPLICANT", null);
        applications.save(application);
        auditService.record(null, "OFFER_RESPONSE", "ADMISSION_APPLICATION", application.getId().toString(), next.name());
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public Page<AdmissionsDtos.ApplicationResponse> search(String query, AdmissionStage stage, String intake,
                                                            UUID programmeId, String queue, Pageable pageable) {
        return applications.search(TenantContext.requireInstitutionId(), blankToNull(query), stage, blankToNull(intake), programmeId,
            blankToNull(queue), AdmissionDocumentStatus.VERIFIED, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AdmissionsDtos.ApplicationResponse application(UUID id) {
        return toResponse(findApplication(id));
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
        if (!reviewTransitions(application.getStage()).contains(request.stage())) {
            throw new IllegalArgumentException("That review transition is not available from the current stage");
        }
        application.changeStage(request.stage());
        application.record(noteOrDefault(request.note(), "Application moved to " + request.stage()), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "REVIEW", "ADMISSION_APPLICATION", id.toString(), request.stage().name());
        return toResponse(application);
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
    public AdmissionsDtos.ApplicationResponse offerAction(UUID id, AdmissionsDtos.OfferRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(id);
        AdmissionStage current = application.getStage();
        if (request.stage() == AdmissionStage.OFFER_ISSUED) {
            if (current != AdmissionStage.APPROVED && current != AdmissionStage.WAITLISTED) {
                throw new IllegalArgumentException("An offer can only be issued to an approved or waitlisted applicant");
            }
            if (request.programmeChoiceId() == null || request.expiresOn() == null) {
                throw new IllegalArgumentException("Select an offered programme and response deadline");
            }
            if (request.expiresOn().isBefore(LocalDate.now())) throw new IllegalArgumentException("Offer deadline must be today or later");
            AdmissionProgrammeChoice choice = application.getChoices().stream()
                .filter(candidate -> candidate.getId().equals(request.programmeChoiceId())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The selected programme is not an applicant choice"));
            application.issueOffer(choice, request.expiresOn());
        } else if (request.stage() == AdmissionStage.WAITLISTED && current == AdmissionStage.APPROVED) {
            application.changeStage(AdmissionStage.WAITLISTED);
        } else if ((request.stage() == AdmissionStage.ACCEPTED || request.stage() == AdmissionStage.DECLINED)
            && current == AdmissionStage.OFFER_ISSUED) {
            application.changeStage(request.stage());
        } else if (request.stage() == AdmissionStage.REJECTED
            && (current == AdmissionStage.APPROVED || current == AdmissionStage.WAITLISTED)) {
            application.changeStage(AdmissionStage.REJECTED);
        } else {
            throw new IllegalArgumentException("That offer decision is not available from the current stage");
        }
        String defaultMessage = request.stage() == AdmissionStage.OFFER_ISSUED
            ? "Offer issued for " + application.getOfferedChoice().getProgramme().getName()
            : "Offer decision changed to " + request.stage();
        application.record(noteOrDefault(request.note(), defaultMessage), "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), request.stage().name(), "ADMISSION_APPLICATION", id.toString(), request.stage().name());
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.ApplicationResponse updateDocument(UUID applicationId, UUID documentId,
                                                              AdmissionsDtos.DocumentStatusRequest request, String actorEmail) {
        AdmissionApplication application = findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        document.changeStatus(request.status());
        boolean allRequiredVerified = application.getDocuments().stream()
            .filter(AdmissionDocument::isRequired)
            .allMatch(item -> item.getStatus() == AdmissionDocumentStatus.VERIFIED);
        if (allRequiredVerified && application.getStage() == AdmissionStage.DOCUMENTS_PENDING) {
            application.changeStage(AdmissionStage.SCREENING);
        } else if (request.status() != AdmissionDocumentStatus.VERIFIED && document.isRequired()
            && application.getStage() != AdmissionStage.DOCUMENTS_PENDING) {
            application.changeStage(AdmissionStage.DOCUMENTS_PENDING);
        }
        String message = noteOrDefault(request.note(), document.getName() + " marked " + request.status());
        application.addDocumentEvent(message, "STAFF", actorId(actorEmail));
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
    public AdmissionsDtos.ApplicationResponse matriculate(UUID id, String actorEmail) {
        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        if (application.getStage() == AdmissionStage.ENROLLED && application.getStudentId() != null) {
            return toResponse(application);
        }
        boolean requiredDocumentsVerified = application.getDocuments().stream()
            .filter(AdmissionDocument::isRequired).allMatch(document -> document.getStatus() == AdmissionDocumentStatus.VERIFIED);
        if (application.getStage() != AdmissionStage.ACCEPTED || !application.isIdentityVerified()
            || !application.isFeesCleared() || !requiredDocumentsVerified || application.getOfferedChoice() == null) {
            throw new IllegalArgumentException("Identity, fees, offer acceptance, and every required document must be cleared before enrollment");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, application.getEmail())) {
            throw new IllegalArgumentException("A student record already exists for this applicant email");
        }
        String studentNumber = "STU-" + LocalDate.now().getYear() + "-" + application.getReference().substring(application.getReference().length() - 12);
        Student student = new Student(studentNumber, application.getFirstName(), application.getLastName(),
            application.getEmail(), application.getOfferedChoice().getProgramme().getId(), LocalDate.now().getYear());
        String kinName = String.join(" ", application.getKinFirstName(),
            application.getKinMiddleName() == null ? "" : application.getKinMiddleName(),
            application.getKinLastName()).replaceAll("\\s+", " ").trim();
        String address = application.getDistrict() == null || application.getDistrict().isBlank()
            ? application.getLocation()
            : application.getLocation() + ", " + application.getDistrict();
        student.updateProfile(application.getPhone(), application.getDateOfBirth(), application.getGender(),
            address, kinName, application.getKinRelationship(), application.getKinPhone(), application.getKinEmail());
        student.assignInstitutionId(institutionId);
        students.save(student);
        UUID actorUserId = actorId(actorEmail);
        if (actorUserId == null) throw new IllegalStateException("Authenticated matriculation actor could not be resolved");
        StudentStatusHistory initialStatus = new StudentStatusHistory(student.getId(), null, StudentStatus.ACTIVE,
            "Student matriculated from an accepted admission application", null, actorUserId);
        initialStatus.assignInstitutionId(institutionId);
        studentStatusHistory.save(initialStatus);
        application.setStudentId(student.getId());
        application.changeStage(AdmissionStage.ENROLLED);
        application.record("Matriculated as " + studentNumber, "STAFF", actorId(actorEmail));
        applications.save(application);
        auditService.record(actorId(actorEmail), "MATRICULATE", "ADMISSION_APPLICATION", id.toString(), studentNumber);
        return toResponse(application);
    }

    @Transactional
    public AdmissionsDtos.IntakeResponse createIntake(AdmissionsDtos.IntakeRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (intakes.existsByInstitutionIdAndNameIgnoreCase(institutionId, request.name().trim())) throw new IllegalArgumentException("An intake with that name already exists");
        AdmissionIntake intake = new AdmissionIntake(request.name().trim(), request.opensOn(), request.closesOn(), request.active());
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
        String normalizedName = request.name().trim();
        if (intakes.existsByInstitutionIdAndNameIgnoreCaseAndIdNot(institutionId, normalizedName, id)) {
            throw new IllegalArgumentException("An intake with that name already exists");
        }
        intake.update(normalizedName, request.opensOn(), request.closesOn(), request.active());
        addIntakeCapacities(intake, request.programmeCapacities());
        auditService.record(actorId(actorEmail), "UPDATE", "ADMISSION_INTAKE", id.toString(), intake.getName());
        return toResponse(intake);
    }

    @Transactional(readOnly = true)
    public List<AdmissionsDtos.IntakeResponse> intakes() {
        return intakes.findAllByInstitutionIdOrderByOpensOnDesc(TenantContext.requireInstitutionId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile documentFile(UUID applicationId, UUID documentId) {
        findApplication(applicationId);
        AdmissionDocument document = documents.findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application document not found"));
        if (document.getStorageKey() == null) throw new IllegalArgumentException("No file is attached to this document");
        byte[] content = documentStorage.retrieve(document.getStorageKey(), document.getCloudinaryPublicId(),
            document.getCloudinaryResourceType(), document.getCloudinaryFormat(), document.getCloudinaryVersion());
        return new DocumentStorageService.StoredFile(content, document.getFileName(), document.getContentType());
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

    private AdmissionApplication documentApplication(AdmissionDocument document) {
        return findApplication(document.getApplicationId());
    }

    private void verifyApplicantToken(AdmissionApplication application, String token) {
        if (token == null || token.isBlank()) throw new AccessDeniedException("Applicant access token is required");
        if (!MessageDigest.isEqual(application.getApplicantTokenHash().getBytes(java.nio.charset.StandardCharsets.US_ASCII),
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
            reference = "APP-" + LocalDate.now().getYear() + "-" + HexFormat.of().formatHex(random).toUpperCase();
        } while (applications.existsByInstitutionIdAndReference(TenantContext.requireInstitutionId(), reference));
        return reference;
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
            case SUBMITTED -> List.of(AdmissionStage.SCREENING, AdmissionStage.DOCUMENTS_PENDING, AdmissionStage.REJECTED);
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
            application.isFeesCleared(), application.getStudentId(),
            application.getOfferedChoice() == null ? null : application.getOfferedChoice().getId(),
            application.getOfferExpiresOn(), application.getCreatedAt(), application.getUpdatedAt(),
            application.getChoices().stream().sorted(java.util.Comparator.comparingInt(AdmissionProgrammeChoice::getPriority))
                .map(choice -> new AdmissionsDtos.ProgrammeChoiceResponse(choice.getId(), choice.getProgramme().getId(),
                    choice.getProgramme().getCode(), choice.getProgramme().getName(), choice.getProgramme().getFaculty(), choice.getPriority())).toList(),
            application.getAcademicResults().stream().map(result -> new AdmissionsDtos.AcademicResultResponse(
                result.getSubject(), result.getGrade(), result.getExaminationBody())).toList(),
            application.getDocuments().stream().map(this::toDocumentResponse).toList(),
            application.getHistory().stream().sorted(java.util.Comparator.comparing(AdmissionHistoryEntry::getOccurredAt))
                .map(event -> new AdmissionsDtos.HistoryResponse(event.getMessage(), AdmissionStage.valueOf(event.getStage()),
                    event.getActorType(), event.getActorUserId(), event.getOccurredAt())).toList()
        );
    }

    private AdmissionsDtos.DocumentResponse toDocumentResponse(AdmissionDocument document) {
        return new AdmissionsDtos.DocumentResponse(document.getId(), document.getName(), document.getStatus(),
            document.isRequired(), document.getFileName(), document.getFileSize());
    }

    private AdmissionsDtos.IntakeResponse toResponse(AdmissionIntake intake) {
        return new AdmissionsDtos.IntakeResponse(intake.getId(), intake.getName(), intake.getOpensOn(),
            intake.getClosesOn(), intake.isActive(), intake.getProgrammeCapacities().stream()
                .map(capacity -> new AdmissionsDtos.IntakeCapacityResponse(capacity.getProgramme().getId(),
                    capacity.getProgramme().getCode(), capacity.getProgramme().getName(), capacity.getSeatCapacity(),
                        applications.countByIntakeAndProgramme(TenantContext.requireInstitutionId(), intake.getName(), capacity.getProgramme().getId())))
                .toList());
    }
}
