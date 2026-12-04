package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_templates")
public class DocumentTemplate extends InstitutionScopedEntity {
    @Column(name = "template_key", nullable = false, length = 80)
    private String templateKey;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "document_title", nullable = false, length = 160)
    private String documentTitle;

    @Column(name = "institution_name", nullable = false, length = 180)
    private String institutionName;

    @Column(name = "institution_address", length = 300)
    private String institutionAddress;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "logo_asset_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID logoAssetId;

    @Column(name = "header_text", length = 300)
    private String headerText;

    @Column(name = "body_text", nullable = false, columnDefinition = "TEXT")
    private String bodyText;

    @Column(name = "signature_label", nullable = false, length = 120)
    private String signatureLabel;

    @Column(name = "footer_text", length = 300)
    private String footerText;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    protected DocumentTemplate() {
    }

    public DocumentTemplate(String templateKey, int version, String name, String documentTitle,
                            String institutionName, String institutionAddress, String logoUrl,
                            String headerText, String bodyText, String signatureLabel,
                            String footerText) {
        this.templateKey = templateKey;
        this.version = version;
        this.name = name;
        this.documentTitle = documentTitle;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.logoUrl = logoUrl;
        this.headerText = headerText;
        this.bodyText = bodyText;
        this.signatureLabel = signatureLabel;
        this.footerText = footerText;
        this.status = "DRAFT";
    }

    public String getTemplateKey() { return templateKey; }
    public int getVersion() { return version; }
    public String getName() { return name; }
    public String getDocumentTitle() { return documentTitle; }
    public String getInstitutionName() { return institutionName; }
    public String getInstitutionAddress() { return institutionAddress; }
    public String getLogoUrl() { return logoUrl; }
    public UUID getLogoAssetId() { return logoAssetId; }
    public String getHeaderText() { return headerText; }
    public String getBodyText() { return bodyText; }
    public String getSignatureLabel() { return signatureLabel; }
    public String getFooterText() { return footerText; }
    public String getStatus() { return status; }
    public UUID getSubmittedBy() { return submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public void setLogoAssetId(UUID logoAssetId) {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Only a draft template can change its branding asset");
        this.logoAssetId = logoAssetId;
    }

    public void updateDraft(String name, String documentTitle, String institutionName,
                            String institutionAddress, String logoUrl, String headerText,
                            String bodyText, String signatureLabel, String footerText, UUID logoAssetId) {
        if (!"DRAFT".equals(status) && !"CHANGES_REQUESTED".equals(status)) {
            throw new IllegalStateException("Only draft templates can be edited");
        }
        this.name = name;
        this.documentTitle = documentTitle;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.logoUrl = logoUrl;
        this.logoAssetId = logoAssetId;
        this.headerText = headerText;
        this.bodyText = bodyText;
        this.signatureLabel = signatureLabel;
        this.footerText = footerText;
        this.status = "DRAFT";
    }

    public void submitForApproval(UUID actorId) {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Only a draft template can be submitted");
        submittedBy = java.util.Objects.requireNonNull(actorId, "actorId");
        submittedAt = Instant.now();
        decidedBy = null;
        decidedAt = null;
        decisionNote = null;
        status = "PENDING_APPROVAL";
    }

    public void approve(UUID actorId, String note) {
        requirePendingApproval();
        UUID requiredActor = java.util.Objects.requireNonNull(actorId, "actorId");
        if (requiredActor.equals(submittedBy)) {
            throw new IllegalArgumentException("The template submitter cannot approve their own template");
        }
        decidedBy = requiredActor;
        decidedAt = Instant.now();
        decisionNote = clean(note);
        status = "PUBLISHED";
    }

    public void requestChanges(UUID actorId, String reason) {
        requirePendingApproval();
        UUID requiredActor = java.util.Objects.requireNonNull(actorId, "actorId");
        if (requiredActor.equals(submittedBy)) {
            throw new IllegalArgumentException("The template submitter cannot review their own template");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required when requesting template changes");
        }
        decidedBy = requiredActor;
        decidedAt = Instant.now();
        decisionNote = reason.trim();
        status = "CHANGES_REQUESTED";
    }

    private void requirePendingApproval() {
        if (!"PENDING_APPROVAL".equals(status)) {
            throw new IllegalStateException("Only templates pending approval can be reviewed");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
