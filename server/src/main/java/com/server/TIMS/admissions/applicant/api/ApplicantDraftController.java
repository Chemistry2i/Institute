package com.server.TIMS.admissions.applicant.api;

import com.server.TIMS.admissions.applicant.application.ApplicantAccountService;
import com.server.TIMS.admissions.applicant.domain.AdmissionApplicationDraft;
import com.server.TIMS.admissions.applicant.repository.AdmissionApplicationDraftRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/admissions/portal/account/draft")
public class ApplicantDraftController {
    private static final int MAX_DRAFT_PAYLOAD_LENGTH = 200_000;

    private final ApplicantAccountService accounts;
    private final AdmissionApplicationDraftRepository drafts;

    public ApplicantDraftController(ApplicantAccountService accounts,
                                    AdmissionApplicationDraftRepository drafts) {
        this.accounts = accounts;
        this.drafts = drafts;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<DraftResponse> getDraft(@RequestHeader("X-Applicant-Token") String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = accounts.requireAccountId(token);
        return drafts.findByInstitutionIdAndApplicantAccountId(institutionId, accountId)
            .map(d -> ResponseEntity.ok(new DraftResponse(
                d.getIntake(), d.getProgrammeName(), d.getCurrentStep(), d.getPayloadJson(), d.getUpdatedAt())))
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Transactional
    public DraftResponse saveDraft(@RequestHeader("X-Applicant-Token") String token,
                                   @Valid @RequestBody SaveDraftRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = accounts.requireAccountId(token);
        if (request.payloadJson().length() > MAX_DRAFT_PAYLOAD_LENGTH) {
            throw new IllegalArgumentException("Draft payload exceeds maximum allowed size");
        }
        String intake = trimToNull(request.intake());
        String programmeName = trimToNull(request.programmeName());
        int step = request.currentStep() == null ? 1 : Math.max(1, Math.min(20, request.currentStep()));

        AdmissionApplicationDraft draft = drafts.findByInstitutionIdAndApplicantAccountId(institutionId, accountId)
            .map(existing -> {
                existing.update(intake, programmeName, step, request.payloadJson());
                return existing;
            })
            .orElseGet(() -> new AdmissionApplicationDraft(
                institutionId, accountId, intake, programmeName, step, request.payloadJson()));
        draft = drafts.save(draft);
        return new DraftResponse(
            draft.getIntake(), draft.getProgrammeName(), draft.getCurrentStep(), draft.getPayloadJson(), draft.getUpdatedAt());
    }

    @DeleteMapping
    @Transactional
    public ResponseEntity<Void> deleteDraft(@RequestHeader("X-Applicant-Token") String token) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = accounts.requireAccountId(token);
        drafts.deleteByInstitutionIdAndApplicantAccountId(institutionId, accountId);
        return ResponseEntity.noContent().build();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record SaveDraftRequest(
        @Size(max = 120) String intake,
        @Size(max = 200) String programmeName,
        Integer currentStep,
        @NotBlank String payloadJson
    ) {}

    public record DraftResponse(
        String intake,
        String programmeName,
        int currentStep,
        String payloadJson,
        Instant updatedAt
    ) {}
}
