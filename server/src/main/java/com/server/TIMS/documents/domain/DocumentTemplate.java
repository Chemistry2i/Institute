package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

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
    public String getHeaderText() { return headerText; }
    public String getBodyText() { return bodyText; }
    public String getSignatureLabel() { return signatureLabel; }
    public String getFooterText() { return footerText; }
    public String getStatus() { return status; }
    public void updateDraft(String name, String documentTitle, String institutionName,
                            String institutionAddress, String logoUrl, String headerText,
                            String bodyText, String signatureLabel, String footerText) {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Published templates are immutable");
        this.name = name;
        this.documentTitle = documentTitle;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.logoUrl = logoUrl;
        this.headerText = headerText;
        this.bodyText = bodyText;
        this.signatureLabel = signatureLabel;
        this.footerText = footerText;
    }
    public void publish() { this.status = "PUBLISHED"; }
}
