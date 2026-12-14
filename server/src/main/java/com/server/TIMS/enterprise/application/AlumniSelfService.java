package com.server.TIMS.enterprise.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.enterprise.api.EnterpriseDtos;
import com.server.TIMS.enterprise.domain.AlumniProfile;
import com.server.TIMS.enterprise.repository.AlumniProfileRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.documents.domain.OfficialDocumentRequest;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.OfficialDocumentRequestRepository;
import com.server.TIMS.enterprise.domain.AlumniDonation;
import com.server.TIMS.enterprise.repository.AlumniDonationRepository;
import com.server.TIMS.security.TenantContext;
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
    private final OfficialDocumentRequestRepository documentRequests;
    private final DocumentTemplateRepository documentTemplates;
    private final UserAccountRepository users;
    private final AuditService audit;

    public AlumniSelfService(AlumniProfileRepository alumniProfiles, AlumniDonationRepository donations,
                             OfficialDocumentRequestRepository documentRequests, DocumentTemplateRepository documentTemplates,
                             UserAccountRepository users, AuditService audit) {
        this.alumniProfiles = alumniProfiles; this.donations = donations; this.documentRequests = documentRequests;
        this.documentTemplates = documentTemplates; this.users = users; this.audit = audit;
    }

    public record AlumniSelfUpdateRequest(String employer, String jobTitle, String email, String phone, boolean mentorshipOptIn) {}
    public record AlumniDonationRequest(BigDecimal amount, String currency, LocalDate donationDate, String purpose, String channel, String reference) {}
    public record AlumniDonationResponse(UUID id, UUID alumniProfileId, BigDecimal amount, String currency, LocalDate donationDate, String purpose, String channel, String reference) {}
    public record TranscriptRequestRequest(UUID templateId, String note) {}
    public record TranscriptRequestResponse(UUID id, UUID studentId, UUID templateId, String status, String requestedAt) {}

    private AlumniProfile myProfile() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) throw new IllegalArgumentException("Alumni record not found for current user");
        UUID institutionId = TenantContext.requireInstitutionId();
        return alumniProfiles.findByInstitutionIdAndEmailIgnoreCase(institutionId, auth.getName())
            .orElseThrow(() -> new IllegalArgumentException("Alumni record not found for current user"));
    }

    @Transactional(readOnly = true)
    public EnterpriseDtos.AlumniResponse myProfileResponse() { return response(myProfile()); }

    @Transactional
    public EnterpriseDtos.AlumniResponse updateMyProfile(AlumniSelfUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AlumniProfile profile = myProfile();
        profile.updateSelfServiceDetails(request.employer(), request.jobTitle(), request.email(), request.phone(), request.mentorshipOptIn());
        alumniProfiles.save(profile);
        UUID actor = users.findByEmailIgnoreCaseAndInstitutionId(
            SecurityContextHolder.getContext().getAuthentication().getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
        audit.record(actor, "UPDATE", "ALUMNI_PROFILE", profile.getId().toString(), "Alumni self-service profile update");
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

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), TenantContext.requireInstitutionId())
            .map(UserAccount::getId).orElse(null);
    }
}
