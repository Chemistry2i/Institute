package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admission_documents")
public class AdmissionDocument extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AdmissionDocumentStatus status = AdmissionDocumentStatus.MISSING;

    @Column(nullable = false)
    private boolean required;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "storage_key", length = 80)
    private String storageKey;

    @Column(name = "storage_url", length = 2048)
    private String storageUrl;

    @Column(name = "cloudinary_public_id", length = 512)
    private String cloudinaryPublicId;

    @Column(name = "cloudinary_resource_type", length = 20)
    private String cloudinaryResourceType;

    @Column(name = "cloudinary_format", length = 20)
    private String cloudinaryFormat;

    @Column(name = "cloudinary_version")
    private Long cloudinaryVersion;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AdmissionDocument() {
    }

    public AdmissionDocument(AdmissionApplication application, String name, boolean required) {
        this.application = application;
        this.name = name;
        this.required = required;
        if (application.getInstitutionId() != null) {
            assignInstitutionId(application.getInstitutionId());
        }
    }

    public void attach(String fileName, String storageKey, String storageUrl, String cloudinaryPublicId,
                       String cloudinaryResourceType, String cloudinaryFormat, long cloudinaryVersion,
                       String contentType, long fileSize) {
        this.fileName = fileName;
        this.storageKey = storageKey;
        this.storageUrl = storageUrl;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.cloudinaryResourceType = cloudinaryResourceType;
        this.cloudinaryFormat = cloudinaryFormat;
        this.cloudinaryVersion = cloudinaryVersion;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.status = AdmissionDocumentStatus.RECEIVED;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(AdmissionDocumentStatus status) {
        if (status == AdmissionDocumentStatus.VERIFIED && storageKey == null) {
            throw new IllegalArgumentException("A document must be uploaded before it can be verified");
        }
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public String getName() { return name; }
    public UUID getApplicationId() { return application.getId(); }
    public AdmissionDocumentStatus getStatus() { return status; }
    public boolean isRequired() { return required; }
    public String getFileName() { return fileName; }
    public String getStorageKey() { return storageKey; }
    public String getStorageUrl() { return storageUrl; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryFormat() { return cloudinaryFormat; }
    public Long getCloudinaryVersion() { return cloudinaryVersion; }
    public String getContentType() { return contentType; }
    public Long getFileSize() { return fileSize; }
    public Instant getUpdatedAt() { return updatedAt; }
}
