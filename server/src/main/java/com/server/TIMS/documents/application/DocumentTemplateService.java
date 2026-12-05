package com.server.TIMS.documents.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.api.DocumentDtos;
import com.server.TIMS.documents.domain.DocumentBrandingAsset;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.IssuedDocument;
import com.server.TIMS.documents.repository.DocumentBrandingAssetRepository;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.Chunk;
import com.lowagie.text.pdf.draw.LineSeparator;

import java.util.UUID;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Objects;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentTemplateService {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([^{}]+)}}");
    private static final Set<String> ALLOWED_PLACEHOLDERS = Set.of(
        "studentName", "studentNumber", "issuedDate", "documentReference",
        "applicationReference", "applicantName", "intake", "studyMode", "programmeChoices", "stage");
    private final DocumentTemplateRepository templates;
    private final DocumentBrandingAssetRepository brandingAssets;
    private final IssuedDocumentRepository issuedDocuments;
    private final StudentRepository students;
    private final AuditService auditService;
    private final DocumentStorageService documentStorage;
    private DocumentGenerationService documentGenerationService;
    private QrCodeRenderingService qrCodeRendering;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setQrCodeRenderingService(QrCodeRenderingService qrCodeRendering) {
        this.qrCodeRendering = qrCodeRendering;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setDocumentGenerationService(DocumentGenerationService documentGenerationService) {
        this.documentGenerationService = documentGenerationService;
    }

    public DocumentTemplateService(DocumentTemplateRepository templates,
                                   DocumentBrandingAssetRepository brandingAssets,
                                   IssuedDocumentRepository issuedDocuments,
                                   StudentRepository students, DocumentStorageService documentStorage,
                                   AuditService auditService) {
        this.templates = templates;
        this.brandingAssets = brandingAssets;
        this.issuedDocuments = issuedDocuments;
        this.students = students;
        this.documentStorage = documentStorage;
        this.auditService = auditService;
    }

    @Transactional
    public DocumentDtos.TemplateResponse create(DocumentDtos.TemplateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        validatePlaceholders(request.bodyText());
        String key = request.templateKey().trim();
        var current = templates.findFirstByInstitutionIdAndTemplateKeyOrderByVersionDesc(institutionId, key);
        int version = current.map(template -> template.getVersion() + 1).orElse(1);
        DocumentTemplate template = new DocumentTemplate(key, version, request.name().trim(),
            request.documentTitle().trim(), request.institutionName().trim(), clean(request.institutionAddress()),
            clean(request.logoUrl()), clean(request.headerText()), request.bodyText().trim(),
            request.signatureLabel().trim(), clean(request.footerText()));
        template.setLogoAssetId(brandingAssetId(request.logoAssetId(), institutionId));
        template.assignInstitutionId(institutionId);
        templates.save(template);
        auditService.record(currentActorId(), "CREATE", "DOCUMENT_TEMPLATE", template.getId().toString(),
            "Draft template version " + version + " created");
        return toResponse(template);
    }

    @Transactional
    public DocumentDtos.TemplateResponse updateDraft(UUID id, DocumentDtos.TemplateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        validatePlaceholders(request.bodyText());
        DocumentTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        if (!template.getTemplateKey().equals(request.templateKey().trim())) {
            throw new IllegalArgumentException("A template version cannot change its template key");
        }
        template.updateDraft(request.name().trim(), request.documentTitle().trim(), request.institutionName().trim(),
            clean(request.institutionAddress()), clean(request.logoUrl()), clean(request.headerText()),
            request.bodyText().trim(), request.signatureLabel().trim(), clean(request.footerText()),
            brandingAssetId(request.logoAssetId(), institutionId));
        auditService.record(currentActorId(), "UPDATE", "DOCUMENT_TEMPLATE", id.toString(), "Draft template updated");
        return toResponse(template);
    }

    @Transactional(readOnly = true)
    public Page<DocumentDtos.TemplateResponse> templates(Pageable pageable) {
        return templates.findAllByInstitutionIdOrderByTemplateKeyAscVersionDesc(
            TenantContext.requireInstitutionId(), pageable).map(this::toResponse);
    }

    @Transactional
    public DocumentDtos.BrandingAssetResponse uploadBrandingAsset(MultipartFile upload) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (upload.getSize() > 2_000_000L) {
            throw new IllegalArgumentException("Branding images must be no larger than 2 MB");
        }
        byte[] content;
        try {
            content = upload.getBytes();
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("The branding image could not be read", exception);
        }
        DocumentStorageService.StoredDocument stored = documentStorage.storeBrandingImage(upload);
        DocumentBrandingAsset asset = new DocumentBrandingAsset(stored.key(), stored.secureUrl(),
            stored.publicId(), stored.resourceType(), stored.format(), stored.version(), stored.contentType(),
            sha256(content), stored.size(), currentActorId());
        asset.assignInstitutionId(institutionId);
        brandingAssets.save(asset);
        auditService.record(currentActorId(), "UPLOAD", "DOCUMENT_BRANDING_ASSET", asset.getId().toString(),
            "Uploaded official document branding image");
        return new DocumentDtos.BrandingAssetResponse(asset.getId(), asset.getContentType(),
            asset.getSha256Hash(), asset.getFileSize(), asset.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile brandingAssetFile(UUID assetId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentBrandingAsset asset = brandingAsset(assetId, institutionId);
        byte[] content = documentStorage.retrieve(asset.getStorageKey(), asset.getCloudinaryPublicId(),
            asset.getCloudinaryResourceType(), asset.getCloudinaryFormat(), asset.getCloudinaryVersion());
        if (!Objects.equals(asset.getSha256Hash(), sha256(content)) || asset.getFileSize() != content.length) {
            throw new IllegalStateException("The branding image failed its integrity check");
        }
        return new DocumentStorageService.StoredFile(content, asset.getStorageKey(), asset.getContentType());
    }

    @Transactional
    public DocumentDtos.PublishResponse submitForApproval(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        template.submitForApproval(currentActorId());
        auditService.record(currentActorId(), "SUBMIT_FOR_APPROVAL", "DOCUMENT_TEMPLATE", id.toString(),
            "Template version " + template.getVersion() + " submitted for approval");
        return new DocumentDtos.PublishResponse(id, template.getStatus());
    }

    @Transactional
    public DocumentDtos.PublishResponse approve(UUID id, String note) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        template.approve(currentActorId(), note);
        auditService.record(currentActorId(), "APPROVE", "DOCUMENT_TEMPLATE", id.toString(),
            "Template version " + template.getVersion() + " approved and published");
        return new DocumentDtos.PublishResponse(id, template.getStatus());
    }

    @Transactional
    public DocumentDtos.PublishResponse requestChanges(UUID id, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        template.requestChanges(currentActorId(), reason);
        auditService.record(currentActorId(), "REQUEST_CHANGES", "DOCUMENT_TEMPLATE", id.toString(),
            "Changes requested for template version " + template.getVersion());
        return new DocumentDtos.PublishResponse(id, template.getStatus());
    }

    @Transactional
    public DocumentDtos.IssuedDocumentResponse issue(DocumentDtos.IssueRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(request.templateId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new IllegalArgumentException("Only published templates can be issued");
        }
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        return issue(template, student, currentActorId(), null);
    }

    @Transactional
    public DocumentDtos.IssuedDocumentResponse revoke(UUID issueId, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        IssuedDocument issued = issuedDocuments.findByIdAndInstitutionIdForUpdate(issueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        issued.revoke(currentActorId(), reason, null);
        auditService.record(currentActorId(), "REVOKE", "OFFICIAL_DOCUMENT", issued.getId().toString(),
            "Revoked official document " + issued.getReference());
        return issuedResponseWithTemplate(issued, institutionId);
    }

    @Transactional
    public DocumentDtos.IssuedDocumentResponse reissue(UUID issueId, DocumentDtos.ReissueRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId();
        IssuedDocument original = issuedDocuments.findByIdAndInstitutionIdForUpdate(issueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        if (!"ACTIVE".equals(original.getStatus())) {
            throw new IllegalArgumentException("Only active issued documents can be reissued");
        }
        if (request.reason() == null || request.reason().isBlank()) {
            throw new IllegalArgumentException("A reason is required to reissue an issued document");
        }
        DocumentTemplate previousTemplate = templates.findByIdAndInstitutionId(original.getTemplateId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Issued template version is missing"));
        DocumentTemplate replacementTemplate = request.templateId() == null
            ? latestPublishedTemplate(previousTemplate.getTemplateKey(), institutionId)
            : templates.findByIdAndInstitutionId(request.templateId(), institutionId)
                .filter(row -> "PUBLISHED".equals(row.getStatus()))
                .orElseThrow(() -> new IllegalArgumentException("Replacement template is not published"));
        if (!latestPublishedTemplate(replacementTemplate.getTemplateKey(), institutionId).getId()
            .equals(replacementTemplate.getId())) {
            throw new IllegalArgumentException("Only the latest published replacement template can be used");
        }
        Student student = students.findByIdAndInstitutionId(original.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Issued document references a missing student"));
        DocumentDtos.IssuedDocumentResponse replacement =
            issue(replacementTemplate, student, actorId, original.getId());
        original.revoke(actorId, request.reason(), replacement.id());
        auditService.record(actorId, "REISSUE", "OFFICIAL_DOCUMENT", original.getId().toString(),
            "Reissued official document as " + replacement.reference());
        return replacement;
    }

    private DocumentDtos.IssuedDocumentResponse issue(DocumentTemplate template, Student student,
                                                       UUID actorId, UUID reissuedFromId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String studentName = student.getFirstName() + " " + student.getLastName();
        String reference = "DOC-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        IssuedDocument issued = new IssuedDocument(reference, template.getId(), student.getId(),
            student.getStudentNumber(), studentName, actorId, template, reissuedFromId);
        issued.assignInstitutionId(institutionId);
        issuedDocuments.save(issued);
        DocumentGenerationService generator = documentGenerationService != null
            ? documentGenerationService
            : new DocumentGenerationService(brandingAssets, documentStorage);
        byte[] verificationQr = qrCodeRendering == null ? null
            : qrCodeRendering.qrPng("/verify/official/" + issued.getReference(), 180);
        byte[] pdf = generator.renderTemplatePdf(template, issued, verificationQr);
        String hash = sha256(pdf);
        DocumentStorageService.StoredDocument stored = documentStorage.storePdf(reference, pdf);
        issued.attachFile(stored.key(), stored.secureUrl(), stored.publicId(), stored.resourceType(),
            stored.format(), stored.version(), hash, stored.size());
        issuedDocuments.save(issued);
        auditService.record(actorId, "ISSUE", "OFFICIAL_DOCUMENT", issued.getId().toString(),
            "Issued " + template.getName() + " to " + student.getStudentNumber());
        return toIssuedResponse(issued, template);
    }

    @Transactional(readOnly = true)
    public Page<DocumentDtos.IssuedDocumentResponse> issued(Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return issuedDocuments.findAllByInstitutionIdOrderByIssuedAtDesc(institutionId, pageable).map(issue -> {
            DocumentTemplate template = templates.findByIdAndInstitutionId(issue.getTemplateId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Issued template version is missing"));
            return toIssuedResponse(issue, template);
        });
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile issuedFileForStudent(UUID issueId, UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        IssuedDocument issued = issuedDocuments.findByIdAndInstitutionId(issueId, institutionId)
            .filter(row -> row.getStudentId().equals(studentId))
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        return issuedFile(issued);
    }

    private DocumentDtos.TemplateResponse toResponse(DocumentTemplate template) {
        return new DocumentDtos.TemplateResponse(template.getId(), template.getTemplateKey(), template.getVersion(),
            template.getName(), template.getDocumentTitle(), template.getInstitutionName(),
            template.getInstitutionAddress(), template.getLogoUrl(), template.getHeaderText(),
            template.getBodyText(), template.getSignatureLabel(), template.getFooterText(), template.getStatus(),
            template.getLogoAssetId(), template.getSubmittedBy(), template.getSubmittedAt(), template.getDecidedBy(),
            template.getDecidedAt(), template.getDecisionNote());
    }

    private DocumentDtos.IssuedDocumentResponse toIssuedResponse(IssuedDocument issue, DocumentTemplate template) {
        return new DocumentDtos.IssuedDocumentResponse(issue.getId(), issue.getReference(), issue.getTemplateId(),
            valueOr(issue.getTemplateNameSnapshot(), template.getName()),
            issue.getTemplateVersionSnapshot() == null ? template.getVersion() : issue.getTemplateVersionSnapshot(),
            issue.getStudentId(), issue.getStudentNumber(),
            issue.getStudentName(), issue.getIssuedAt(), toResponse(template),
            issue.getSha256Hash(), issue.getFileSize(),
            valueOr(issue.getDocumentTitleSnapshot(), template.getDocumentTitle()),
            valueOr(issue.getInstitutionNameSnapshot(), template.getInstitutionName()), issue.getStatus(),
            issue.getRevokedAt(), issue.getRevokedBy(), issue.getRevocationReason(), issue.getReissuedFromId(),
            issue.getReissuedDocumentId());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validatePlaceholders(String body) {
        Matcher matcher = PLACEHOLDER.matcher(body);
        while (matcher.find()) {
            if (!ALLOWED_PLACEHOLDERS.contains(matcher.group(1))) {
                throw new IllegalArgumentException("Unsupported document placeholder: " + matcher.group());
            }
        }
    }

    private byte[] renderPdf(DocumentTemplate template, IssuedDocument issued) {
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                Document document = new Document(PageSize.A4, 50, 50, 50, 50);
                PdfWriter.getInstance(document, output);
                document.open();
                Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
                Font normal = new Font(Font.HELVETICA, 11);
                Font small = new Font(Font.HELVETICA, 9);

                if (template.getLogoAssetId() != null) {
                    UUID institutionId = TenantContext.requireInstitutionId();
                    DocumentBrandingAsset asset = brandingAsset(template.getLogoAssetId(), institutionId);
                    byte[] imageBytes = documentStorage.retrieve(asset.getStorageKey(), asset.getCloudinaryPublicId(),
                        asset.getCloudinaryResourceType(), asset.getCloudinaryFormat(), asset.getCloudinaryVersion());
                    if (!Objects.equals(asset.getSha256Hash(), sha256(imageBytes))
                        || asset.getFileSize() != imageBytes.length) {
                        throw new IllegalStateException("The branding image failed its integrity check");
                    }
                    Image logo = Image.getInstance(imageBytes);
                    logo.scaleToFit(140, 70);
                    logo.setAlignment(Element.ALIGN_CENTER);
                    document.add(logo);
                }
                Paragraph institution = new Paragraph(template.getInstitutionName(), titleFont);
                institution.setAlignment(Element.ALIGN_CENTER);
                document.add(institution);
                if (template.getInstitutionAddress() != null) {
                    Paragraph address = new Paragraph(template.getInstitutionAddress(), small);
                    address.setAlignment(Element.ALIGN_CENTER);
                    document.add(address);
                }
                if (template.getHeaderText() != null) document.add(new Paragraph(template.getHeaderText(), small));
                document.add(new Chunk(new LineSeparator()));
                document.add(new Paragraph("REFERENCE: " + issued.getReference(), small));
                document.add(new Paragraph(template.getDocumentTitle(), titleFont));

                String date = DateTimeFormatter.ISO_LOCAL_DATE.format(
                    issued.getIssuedAt().atZone(ZoneId.of("UTC")).toLocalDate());
                String body = template.getBodyText()
                    .replace("{{studentName}}", issued.getStudentName())
                    .replace("{{studentNumber}}", issued.getStudentNumber())
                    .replace("{{issuedDate}}", date)
                    .replace("{{documentReference}}", issued.getReference());
                for (String line : body.split("\\R", -1)) {
                    document.add(new Paragraph(line.isBlank() ? " " : line, normal));
                }
                document.add(Chunk.NEWLINE);
                Paragraph signature = new Paragraph(template.getSignatureLabel(), normal);
                signature.setAlignment(Element.ALIGN_RIGHT);
                document.add(signature);
                if (template.getFooterText() != null) {
                    Paragraph footer = new Paragraph(template.getFooterText(), small);
                    footer.setAlignment(Element.ALIGN_CENTER);
                    document.add(footer);
                }
                document.close();
                return output.toByteArray();
            } catch (Exception exception) {
                throw new IllegalStateException("Issued PDF could not be generated", exception);
            }
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile issuedFile(UUID issueId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        IssuedDocument issued = issuedDocuments.findByIdAndInstitutionId(issueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        if (issued.getStorageKey() == null) {
            throw new IllegalArgumentException("Issued PDF is not stored");
        }
        return issuedFile(issued);
    }

    private DocumentStorageService.StoredFile issuedFile(IssuedDocument issued) {
        if (!"ACTIVE".equals(issued.getStatus())) {
            throw new IllegalStateException("This issued document has been revoked");
        }
        VerifiedPdf verified = verifyContent(issued);
        if (!verified.valid()) {
            throw new IllegalStateException("The issued PDF failed its integrity check");
        }
        return new DocumentStorageService.StoredFile(verified.content(), issued.getReference() + ".pdf", "application/pdf");
    }

    @Transactional(readOnly = true)
    public DocumentDtos.VerificationResponse verify(UUID issueId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        IssuedDocument issued = issuedDocuments.findByIdAndInstitutionId(issueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        return verify(issued);
    }

    @Transactional(readOnly = true)
    public DocumentDtos.VerificationResponse verifyForStudent(UUID issueId, UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        IssuedDocument issued = issuedDocuments.findByIdAndInstitutionId(issueId, institutionId)
            .filter(row -> row.getStudentId().equals(studentId))
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        return verify(issued);
    }

    private DocumentDtos.VerificationResponse verify(IssuedDocument issued) {
        VerifiedPdf pdf = verifyContent(issued);
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(issued.getTemplateId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Issued template version is missing"));
        return new DocumentDtos.VerificationResponse(issued.getReference(), issued.getIssuedAt(),
            valueOr(issued.getDocumentTitleSnapshot(), template.getDocumentTitle()),
            valueOr(issued.getTemplateNameSnapshot(), template.getName()),
            valueOr(issued.getInstitutionNameSnapshot(), template.getInstitutionName()),
            issued.getTemplateVersionSnapshot() == null ? template.getVersion() : issued.getTemplateVersionSnapshot(),
            issued.getStatus(), pdf.valid() ? "VERIFIED" : "FAILED", issued.getSha256Hash(), pdf.actualHash(),
            issued.getFileSize(), pdf.content().length);
    }

    private VerifiedPdf verifyContent(IssuedDocument issued) {
        if (issued.getStorageKey() == null) {
            throw new IllegalArgumentException("Issued PDF is not stored");
        }
        byte[] content = documentStorage.retrieve(issued.getStorageKey(), issued.getCloudinaryPublicId(),
            issued.getCloudinaryResourceType(), issued.getCloudinaryFormat(), issued.getCloudinaryVersion());
        String actualHash = sha256(content);
        boolean validPdf = content.length >= 5 && content[0] == '%' && content[1] == 'P'
            && content[2] == 'D' && content[3] == 'F' && content[4] == '-';
        boolean matches = validPdf && Objects.equals(issued.getSha256Hash(), actualHash)
            && Objects.equals(issued.getFileSize(), (long) content.length);
        return new VerifiedPdf(content, actualHash, matches);
    }

    private DocumentDtos.IssuedDocumentResponse issuedResponseWithTemplate(IssuedDocument issued,
                                                                           UUID institutionId) {
        DocumentTemplate template = templates.findByIdAndInstitutionId(issued.getTemplateId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Issued template version is missing"));
        return toIssuedResponse(issued, template);
    }

    private DocumentBrandingAsset brandingAsset(UUID assetId, UUID institutionId) {
        return brandingAssets.findByIdAndInstitutionId(assetId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document branding asset not found"));
    }

    private UUID brandingAssetId(UUID assetId, UUID institutionId) {
        if (assetId == null) return null;
        brandingAsset(assetId, institutionId);
        return assetId;
    }

    private DocumentTemplate latestPublishedTemplate(String key, UUID institutionId) {
        return templates.findAllByInstitutionIdAndStatusOrderByTemplateKeyAscVersionDesc(institutionId, "PUBLISHED")
            .stream()
            .filter(template -> template.getTemplateKey().equals(key))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No published replacement template is available"));
    }

    private String valueOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private UUID currentActorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof com.server.TIMS.security.TenantUserDetails user)) {
            throw new IllegalStateException("An authenticated tenant user is required");
        }
        return user.getUserId();
    }

    private record VerifiedPdf(byte[] content, String actualHash, boolean valid) {}
}
