package com.server.TIMS.student.api;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.domain.SponsorRelationshipType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SponsorRelationshipDtos {
    private SponsorRelationshipDtos() {}

    public enum Decision {
        CONSENT,
        DECLINE,
        REVOKE
    }

    public record Request(@NotBlank @Email @Size(max = 180) String sponsorEmail,
                          @NotNull SponsorRelationshipType relationshipType,
                          @NotBlank @Size(max = 1000) String reason) {}

    public record DecisionRequest(@NotNull Decision decision, @Size(max = 1000) String reason) {}

    public record RelationshipResponse(UUID id, UUID studentId, String studentName,
                                       UUID sponsorAccountId, String sponsorName, String sponsorEmail,
                                       SponsorRelationshipType relationshipType, SponsorConsentStatus status,
                                       Instant requestedAt, Instant consentedAt) {}

    public record SponsoredStudentResponse(UUID relationshipId, UUID studentId, String studentNumber,
                                           String firstName, String lastName, UUID programmeId,
                                           SponsorRelationshipType relationshipType, Instant consentedAt) {}

    public record AcademicSummaryResponse(UUID studentId, String studentNumber, String firstName, String lastName,
                                          SponsorRelationshipType relationshipType, Instant consentedAt,
                                          List<RegistrationDtos.StudentHistoryResponse> registrationHistory,
                                          StudentAcademicDtos.TranscriptResponse transcript) {}

    public record FinanceSummaryResponse(UUID studentId, String studentNumber, String firstName, String lastName,
                                         SponsorRelationshipType relationshipType, Instant consentedAt,
                                         FinanceDtos.AccountStatement statement,
                                         List<FinanceDtos.PaymentResponse> receipts) {}

    public record SponsorshipLedgerResponse(UUID studentId, String studentNumber, String firstName, String lastName,
                                            SponsorRelationshipType relationshipType, Instant consentedAt,
                                            List<FinanceDtos.PaymentResponse> contributions) {}
}
