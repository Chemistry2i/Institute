package com.server.TIMS.documents.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.api.DocumentDtos;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.IssuedDocument;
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

import java.util.UUID;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentTemplateService {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([^{}]+)}}");
    private static final Set<String> ALLOWED_PLACEHOLDERS = Set.of(
        "studentName", "studentNumber", "issuedDate", "documentReference");
    private final DocumentTemplateRepository templates;
    private final IssuedDocumentRepository issuedDocuments;
    private final StudentRepository students;
    private final AuditService auditService;

    public DocumentTemplateService(DocumentTemplateRepository templates, IssuedDocumentRepository issuedDocuments,
                                   StudentRepository students, AuditService auditService) {
        this.templates = templates;
        this.issuedDocuments = issuedDocuments;
        this.students = students;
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
            request.bodyText().trim(), request.signatureLabel().trim(), clean(request.footerText()));
        auditService.record(currentActorId(), "UPDATE", "DOCUMENT_TEMPLATE", id.toString(), "Draft template updated");
        return toResponse(template);
    }

    @Transactional(readOnly = true)
    public Page<DocumentDtos.TemplateResponse> templates(Pageable pageable) {
        return templates.findAllByInstitutionIdOrderByTemplateKeyAscVersionDesc(
            TenantContext.requireInstitutionId(), pageable).map(this::toResponse);
    }

    @Transactional
    public DocumentDtos.PublishResponse publish(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
        if (!"DRAFT".equals(template.getStatus())) throw new IllegalArgumentException("Template is already published");
        template.publish();
        auditService.record(currentActorId(), "PUBLISH", "DOCUMENT_TEMPLATE", id.toString(),
            "Template version " + template.getVersion() + " published");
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
        String studentName = student.getFirstName() + " " + student.getLastName();
        String reference = "DOC-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        UUID actorId = currentActorId();
        IssuedDocument issued = new IssuedDocument(reference, template.getId(), student.getId(),
            student.getStudentNumber(), studentName, actorId);
        issued.assignInstitutionId(institutionId);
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

    private DocumentDtos.TemplateResponse toResponse(DocumentTemplate template) {
        return new DocumentDtos.TemplateResponse(template.getId(), template.getTemplateKey(), template.getVersion(),
            template.getName(), template.getDocumentTitle(), template.getInstitutionName(),
            template.getInstitutionAddress(), template.getLogoUrl(), template.getHeaderText(),
            template.getBodyText(), template.getSignatureLabel(), template.getFooterText(), template.getStatus());
    }

    private DocumentDtos.IssuedDocumentResponse toIssuedResponse(IssuedDocument issue, DocumentTemplate template) {
        return new DocumentDtos.IssuedDocumentResponse(issue.getId(), issue.getReference(), template.getId(),
            template.getName(), template.getVersion(), issue.getStudentId(), issue.getStudentNumber(),
            issue.getStudentName(), issue.getIssuedAt(), toResponse(template));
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

        private UUID currentActorId() {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            return authentication != null && authentication.getPrincipal() instanceof com.server.TIMS.security.TenantUserDetails user
                ? user.getUserId() : null;
        }
    }
}
