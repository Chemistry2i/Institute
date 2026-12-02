package com.server.TIMS.documents.api;

import com.server.TIMS.documents.domain.DocumentRequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class DocumentRequestDtos {
    private DocumentRequestDtos() {}

    public record TemplateOption(UUID id, String templateKey, int version, String name, String documentTitle) {}

    public record CreateRequest(@NotNull UUID templateId, @Size(max = 1000) String note) {}

    public record DecisionRequest(@NotNull Boolean approved, @Size(max = 1000) String note) {}

    public record Response(UUID id, UUID templateId, String templateName, String documentTitle, int templateVersion,
                           UUID studentId, String requestNote, DocumentRequestStatus status, Instant requestedAt,
                           Instant decidedAt, String decisionNote, UUID issuedDocumentId) {}
}
