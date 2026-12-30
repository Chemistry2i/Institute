package com.server.TIMS.enterprise.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.enterprise.api.EnterpriseDtos;
import com.server.TIMS.enterprise.domain.AlumniProfile;
import com.server.TIMS.enterprise.repository.AlumniProfileRepository;
import com.server.TIMS.documents.domain.OfficialDocumentRequest;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.OfficialDocumentRequestRepository;
import com.server.TIMS.enterprise.domain.AlumniDonation;
import com.server.TIMS.enterprise.domain.AlumniCareerOutcome;
import com.server.TIMS.enterprise.repository.AlumniCareerOutcomeRepository;
import com.server.TIMS.enterprise.repository.AlumniDonationRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class AlumniSelfService {
    private final AlumniProfileRepository alumniProfiles;
    private final AlumniDonationRepository donations;
    private final AlumniCareerOutcomeRepository careerOutcomes;
    private final OfficialDocumentRequestRepository documentRequests;
    private final DocumentTemplateRepository documentTemplates;
    private final StudentRepository students;
    private final AuditService audit;

    public AlumniSelfService(AlumniProfileRepository alumniProfiles, AlumniDonationRepository donations,
                             AlumniCareerOutcomeRepository careerOutcomes,
                             OfficialDocumentRequestRepository documentRequests, DocumentTemplateRepository documentTemplates,
                             StudentRepository students, AuditService audit) {
        this.alumniProfiles = alumniProfiles; this.donations = donations; this.careerOutcomes = careerOutcomes; this.documentRequests = documentRequests;
        this.documentTemplates = documentTemplates; this.students = students; this.audit = audit;
    }

    public record AlumniSelfUpdateRequest(String employer, String jobTitle, String email, String phone, boolean mentorshipOptIn) {}
    public record AlumniDonationRequest(BigDecimal amount, String currency, LocalDate donationDate, String purpose, String channel, String reference) {}
    public record AlumniDonationResponse(UUID id, UUID alumniProfileId, BigDecimal amount, String currency, LocalDate donationDate, String purpose, String channel, String reference) {}
    public record TranscriptRequestRequest(UUID templateId, String note) {}
    public record TranscriptRequestResponse(UUID id, UUID studentId, UUID templateId, String status, String requestedAt) {}
    public record CareerOutcomeRequest(String employmentStatus, String employerName, String jobTitle, String industry,
                                       String salaryBand, String furtherStudyInstitution, String notes) {}
    public record CareerOutcomeResponse(UUID id, UUID alumniId, String employmentStatus, String employerName, String jobTitle,
                                        String industry, String salaryBand, String furtherStudyInstitution, String notes,
                                        java.time.Instant recordedAt) {}
    public record MentorResponse(UUID alumniId, String programmeName, String employer, String jobTitle, int graduationYear, String email) {}

    private static final java.util.Set<String> EMPLOYMENT_STATUSES =
        java.util.Set.of("EMPLOYED", "SELF_EMPLOYED", "FURTHER_STUDY", "UNEMPLOYED", "SEEKING", "OTHER");

    private AlumniProfile myProfile() {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails user = currentUser();
        Student student = students.findByInstitutionIdAndAccountId(institutionId, user.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("Alumni record not found for current user"));
        return alumniProfiles.findByInstitutionIdAndStudentId(institutionId, student.getId())
            .orElseThrow(() -> new IllegalArgumentException("Alumni record not found for current user"));
    }

    @Transactional(readOnly = true)
    public EnterpriseDtos.AlumniResponse myProfileResponse() { return response(myProfile()); }

    @Transactional
    public EnterpriseDtos.AlumniResponse updateMyProfile(AlumniSelfUpdateRequest request) {
        AlumniProfile profile = myProfile();
        profile.updateSelfServiceDetails(request.employer(), request.jobTitle(), request.email(), request.phone(), request.mentorshipOptIn());
        alumniProfiles.save(profile);
        audit.record(currentUser().getUserId(), "UPDATE", "ALUMNI_PROFILE", profile.getId().toString(),
            "Alumni self-service profile update");
        return response(profile);
    }

    private EnterpriseDtos.AlumniResponse response(AlumniProfile p) {
        return new EnterpriseDtos.AlumniResponse(p.getId(), p.getStudentId(), p.getGraduationYear(), p.getProgrammeName(),
            p.getAwardClassification(), p.getEmployer(), p.getJobTitle(), p.getEmail(), p.getPhone(), p.isMentorshipOptIn(), p.getCreatedAt());
    }

    @Transactional
    public AlumniDonationResponse donate(AlumniDonationRequest request) {
        AlumniProfile profile = myProfile();
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new IllegalArgumentException("Donation amount must be greater than zero");
        }
        AlumniDonation donation = new AlumniDonation(profile.getId(), profile.getStudentId(), request.amount(),
            request.currency() == null || request.currency().isBlank() ? "UGX" : request.currency(),
            request.donationDate() == null ? LocalDate.now() : request.donationDate(),
            request.purpose(), request.channel(), request.reference());
        donation.assignInstitutionId(TenantContext.requireInstitutionId());
        donations.save(donation);
        audit.record(actorId(), "CREATE", "ALUMNI_DONATION", donation.getId().toString(),
            "Alumni donation of " + donation.getAmount() + " " + donation.getCurrency());
        return donationResponse(donation);
    }

    @Transactional(readOnly = true)
    public List<AlumniDonationResponse> myDonations() {
        AlumniProfile profile = myProfile();
        return donations.findAllByInstitutionIdAndAlumniProfileIdOrderByDonationDateDesc(
            TenantContext.requireInstitutionId(), profile.getId()).stream().map(this::donationResponse).toList();
    }

    private AlumniDonationResponse donationResponse(AlumniDonation d) {
        return new AlumniDonationResponse(d.getId(), d.getAlumniProfileId(), d.getAmount(), d.getCurrency(),
            d.getDonationDate(), d.getPurpose(), d.getChannel(), d.getReference());
    }

    @Transactional
    public TranscriptRequestResponse requestTranscript(TranscriptRequestRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AlumniProfile profile = myProfile();
        UUID templateId = request.templateId();
        if (templateId == null) {
            templateId = documentTemplates.findFirstByInstitutionIdAndTemplateKeyAndStatusOrderByVersionDesc(
                institutionId, "ACADEMIC_TRANSCRIPT", "PUBLISHED")
                .map(t -> t.getId())
                .orElseThrow(() -> new IllegalArgumentException("No published academic transcript template is configured"));
        } else {
            final UUID requestedTemplateId = templateId;
            documentTemplates.findByIdAndInstitutionId(requestedTemplateId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        }
        OfficialDocumentRequest documentRequest = new OfficialDocumentRequest(profile.getStudentId(), templateId,
            request.note() == null ? "Alumni transcript request" : request.note(), actorId());
        documentRequest.assignInstitutionId(institutionId);
        documentRequests.save(documentRequest);
        audit.record(actorId(), "REQUEST", "OFFICIAL_DOCUMENT_REQUEST", documentRequest.getId().toString(),
            "Alumni transcript self-request");
        return new TranscriptRequestResponse(documentRequest.getId(), documentRequest.getStudentId(),
            documentRequest.getTemplateId(), String.valueOf(documentRequest.getStatus()),
            String.valueOf(documentRequest.getRequestedAt()));
    }

    @Transactional
    public CareerOutcomeResponse recordCareerOutcome(CareerOutcomeRequest request) {
        AlumniProfile profile = myProfile();
        String status = request.employmentStatus() == null ? "" : request.employmentStatus().trim().toUpperCase();
        if (!EMPLOYMENT_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Employment status must be one of EMPLOYED, SELF_EMPLOYED, FURTHER_STUDY, UNEMPLOYED, SEEKING, OTHER");
        }
        AlumniCareerOutcome outcome = new AlumniCareerOutcome(profile.getId(), status,
            blank(request.employerName()), blank(request.jobTitle()), blank(request.industry()),
            blank(request.salaryBand()), blank(request.furtherStudyInstitution()), blank(request.notes()));
        outcome.assignInstitutionId(TenantContext.requireInstitutionId());
        careerOutcomes.save(outcome);
        audit.record(actorId(), "CREATE", "ALUMNI_CAREER_OUTCOME", outcome.getId().toString(),
            "Alumni career outcome recorded: " + status);
        return careerResponse(outcome);
    }

    @Transactional(readOnly = true)
    public List<CareerOutcomeResponse> myCareerOutcomes() {
        AlumniProfile profile = myProfile();
        return careerOutcomes.findByInstitutionIdAndAlumniIdOrderByRecordedAtDesc(
            TenantContext.requireInstitutionId(), profile.getId()).stream().map(this::careerResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MentorResponse> availableMentors() {
        UUID institutionId = TenantContext.requireInstitutionId();
        AlumniProfile me = myProfile();
        return alumniProfiles.findByInstitutionIdAndMentorshipOptInTrueOrderByGraduationYearDesc(institutionId).stream()
            .filter(p -> !p.getId().equals(me.getId()))
            .map(p -> new MentorResponse(p.getId(), p.getProgrammeName(), p.getEmployer(), p.getJobTitle(), p.getGraduationYear(), p.getEmail()))
            .toList();
    }

    private CareerOutcomeResponse careerResponse(AlumniCareerOutcome o) {
        return new CareerOutcomeResponse(o.getId(), o.getAlumniId(), o.getEmploymentStatus(), o.getEmployerName(),
            o.getJobTitle(), o.getIndustry(), o.getSalaryBand(), o.getFurtherStudyInstitution(), o.getNotes(), o.getRecordedAt());
    }

    private String blank(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private UUID actorId() {
        return currentUser().getUserId();
    }

    private TenantUserDetails currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
            || !(auth.getPrincipal() instanceof TenantUserDetails user)
            || !user.getInstitutionId().equals(TenantContext.requireInstitutionId())) {
            throw new IllegalArgumentException("A current institution user is required");
        }
        return user;
    }
}
