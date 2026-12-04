package com.server.TIMS.documents.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class DocumentDtos {
    private DocumentDtos() {}

    public record TemplateRequest(
        @NotBlank @Size(max = 80) String templateKey,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 160) String documentTitle,
        @NotBlank @Size(max = 180) String institutionName,
        @Size(max = 300) String institutionAddress,
        @Size(max = 500) String logoUrl,
        UUID logoAssetId,
        @Size(max = 300) String headerText,
        @NotBlank @Size(max = 10000) String bodyText,
        @NotBlank @Size(max = 120) String signatureLabel,
        @Size(max = 300) String footerText
    ) {}

    public record TemplateResponse(UUID id, String templateKey, int version, String name, String documentTitle,
                                   String institutionName, String institutionAddress, String logoUrl,
                                   String headerText, String bodyText, String signatureLabel,
                                   String footerText, String status, UUID logoAssetId, UUID submittedBy,
                                   Instant submittedAt, UUID decidedBy, Instant decidedAt, String decisionNote) {}

    public record PublishResponse(UUID id, String status) {}

    public record ReviewRequest(@Size(max = 1000) String note) {}

    public record RevokeRequest(@NotBlank @Size(max = 1000) String reason) {}

    public record ReissueRequest(@NotBlank @Size(max = 1000) String reason, UUID templateId) {}

    public record BrandingAssetResponse(UUID id, String contentType, String sha256Hash,
                                        long fileSize, Instant uploadedAt) {}

    public record IssueRequest(@jakarta.validation.constraints.NotNull UUID templateId,
                               @jakarta.validation.constraints.NotBlank @Size(max = 30) String studentNumber) {}

    public record IssuedDocumentResponse(UUID id, String reference, UUID templateId, String templateName,
                                         int templateVersion, UUID studentId, String studentNumber,
                                         String studentName, Instant issuedAt, TemplateResponse template,
                                         String sha256Hash, Long fileSize, String documentTitleSnapshot,
                                         String institutionNameSnapshot, String status, Instant revokedAt,
                                         UUID revokedBy, String revocationReason, UUID reissuedFromId,
                                         UUID reissuedDocumentId) {}

    public record VerificationResponse(String reference, Instant issuedAt, String documentTitle,
                                       String templateName, String institutionName, int templateVersion,
                                       String documentStatus, String integrityStatus, String recordedSha256,
                                       String actualSha256, Long recordedFileSize, long actualFileSize) {}
}
