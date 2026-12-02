package com.server.TIMS.documents.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.api.DocumentDtos;
import com.server.TIMS.documents.api.DocumentRequestDtos;
import com.server.TIMS.documents.domain.DocumentRequestStatus;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.OfficialDocumentRequest;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.OfficialDocumentRequestRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentRequestService {
    private final DocumentTemplateRepository templates;
    private final OfficialDocumentRequestRepository requests;
    private final StudentRepository students;
    private final CurrentStudentProvider currentStudent;
    private final DocumentTemplateService documents;
    private final AuditService audit;

    public DocumentRequestService(DocumentTemplateRepository templates,
                                  OfficialDocumentRequestRepository requests,
                                  StudentRepository students,
                                  CurrentStudentProvider currentStudent,
                                  DocumentTemplateService documents,
                                  AuditService audit) {
        this.templates = templates;
        this.requests = requests;
        this.students = students;
        this.currentStudent = currentStudent;
        this.documents = documents;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DocumentRequestDtos.TemplateOption> availableTemplates() {
        UUID institutionId = TenantContext.requireInstitutionId();
        currentStudent.currentStudent();
        Map<String, DocumentTemplate> latestPublished = new LinkedHashMap<>();
        templates.findAllByInstitutionIdAndStatusOrderByTemplateKeyAscVersionDesc(institutionId, "PUBLISHED")
            .forEach(template -> latestPublished.putIfAbsent(template.getTemplateKey(), template));
        return latestPublished.values().stream().map(this::templateOption).toList();
    }

    @Transactional
    public DocumentRequestDtos.Response create(DocumentRequestDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student linkedStudent = currentStudent.currentStudent();
        Student student = students.findByIdAndInstitutionIdForUpdate(linkedStudent.getId(), institutionId)
            .orElseThrow(() -> new AccessDeniedException("Authenticated account is not linked to a student record"));
        if (!linkedStudent.getAccountId().equals(student.getAccountId())) {
            throw new AccessDeniedException("Authenticated account is not linked to a student record");
        }
        DocumentTemplate template = publishedTemplate(request.templateId(), institutionId);
        if (requests.existsByInstitutionIdAndStudentIdAndTemplateIdAndStatus(
            institutionId, student.getId(), template.getId(), DocumentRequestStatus.PENDING)) {
            throw new IllegalArgumentException("A request for this document is already pending");
        }
        OfficialDocumentRequest row = new OfficialDocumentRequest(student.getId(), template.getId(),
            clean(request.note()), student.getAccountId());
        row.assignInstitutionId(institutionId);
        requests.save(row);
        audit.record(student.getAccountId(), "REQUEST", "OFFICIAL_DOCUMENT_REQUEST", row.getId().toString(),
            "Student requested a published official document");
        return response(row, template);
    }

    @Transactional(readOnly = true)
    public Page<DocumentRequestDtos.Response> myRequests(Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return requests.findAllByInstitutionIdAndStudentIdOrderByRequestedAtDesc(
                institutionId, student.getId(), pageable)
            .map(row -> response(row, template(row.getTemplateId(), institutionId)));
    }

    @Transactional(readOnly = true)
    public Page<DocumentRequestDtos.Response> reviewQueue(DocumentRequestStatus status, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        DocumentRequestStatus filter = status == null ? DocumentRequestStatus.PENDING : status;
        Page<OfficialDocumentRequest> page = requests.findAllByInstitutionIdAndStatusOrderByRequestedAtAsc(
            institutionId, filter, pageable);
        return page.map(row -> response(row, template(row.getTemplateId(), institutionId)));
    }

    @Transactional
    public DocumentRequestDtos.Response decide(UUID requestId, DocumentRequestDtos.DecisionRequest decision) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId(institutionId);
        OfficialDocumentRequest row = requests.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document request not found"));
        if (row.getStatus() != DocumentRequestStatus.PENDING) {
            throw new IllegalArgumentException("Only pending document requests can be decided");
        }
        DocumentTemplate template = template(row.getTemplateId(), institutionId);
        String note = clean(decision.note());
        if (Boolean.TRUE.equals(decision.approved())) {
            if (!"PUBLISHED".equals(template.getStatus())) {
                throw new IllegalArgumentException("Only published templates can be issued");
            }
            Student student = students.findByIdAndInstitutionId(row.getStudentId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Document request references a missing student"));
            DocumentDtos.IssuedDocumentResponse issued = documents.issue(
                new DocumentDtos.IssueRequest(template.getId(), student.getStudentNumber()));
            row.issue(issued.id(), actorId, note);
            audit.record(actorId, "ISSUE", "OFFICIAL_DOCUMENT_REQUEST", row.getId().toString(),
                "Document request fulfilled");
        } else {
            row.decline(actorId, note);
            audit.record(actorId, "DECLINE", "OFFICIAL_DOCUMENT_REQUEST", row.getId().toString(),
                "Document request declined");
        }
        return response(row, template);
    }

    private DocumentTemplate publishedTemplate(UUID templateId, UUID institutionId) {
        DocumentTemplate template = template(templateId, institutionId);
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new IllegalArgumentException("Only published templates can be requested");
        }
        DocumentTemplate latestPublished = templates
            .findAllByInstitutionIdAndStatusOrderByTemplateKeyAscVersionDesc(institutionId, "PUBLISHED")
            .stream()
            .filter(candidate -> candidate.getTemplateKey().equals(template.getTemplateKey()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Document template is not currently available"));
        if (!latestPublished.getId().equals(templateId)) {
            throw new IllegalArgumentException("Only the latest published template can be requested");
        }
        return template;
    }

    private DocumentTemplate template(UUID templateId, UUID institutionId) {
        return templates.findByIdAndInstitutionId(templateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Document template not found"));
    }

    private DocumentRequestDtos.TemplateOption templateOption(DocumentTemplate template) {
        return new DocumentRequestDtos.TemplateOption(template.getId(), template.getTemplateKey(),
            template.getVersion(), template.getName(), template.getDocumentTitle());
    }

    private DocumentRequestDtos.Response response(OfficialDocumentRequest row, DocumentTemplate template) {
        return new DocumentRequestDtos.Response(row.getId(), row.getTemplateId(), template.getName(),
            template.getDocumentTitle(), template.getVersion(), row.getStudentId(), row.getRequestNote(),
            row.getStatus(), row.getRequestedAt(), row.getDecidedAt(), row.getDecisionNote(),
            row.getIssuedDocumentId());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID currentActorId(UUID institutionId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails user)
            || !institutionId.equals(user.getInstitutionId())) {
            throw new AccessDeniedException("An authenticated tenant user is required");
        }
        return user.getUserId();
    }
}
