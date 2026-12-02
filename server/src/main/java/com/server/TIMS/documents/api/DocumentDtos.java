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
        @Size(max = 300) String headerText,
        @NotBlank @Size(max = 10000) String bodyText,
        @NotBlank @Size(max = 120) String signatureLabel,
        @Size(max = 300) String footerText
    ) {}

    public record TemplateResponse(UUID id, String templateKey, int version, String name, String documentTitle,
                                   String institutionName, String institutionAddress, String logoUrl,
                                   String headerText, String bodyText, String signatureLabel,
                                   String footerText, String status) {}

    public record PublishResponse(UUID id, String status) {}

    public record IssueRequest(@jakarta.validation.constraints.NotNull UUID templateId,
                               @jakarta.validation.constraints.NotBlank @Size(max = 30) String studentNumber) {}

    public record IssuedDocumentResponse(UUID id, String reference, UUID templateId, String templateName,
                                         int templateVersion, UUID studentId, String studentNumber,
                                         String studentName, Instant issuedAt, TemplateResponse template,
                                         String sha256Hash, Long fileSize) {}
}
