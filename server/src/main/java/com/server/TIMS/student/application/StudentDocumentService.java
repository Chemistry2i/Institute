package com.server.TIMS.student.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.StudentDocumentDtos;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentDocument;
import com.server.TIMS.student.domain.StudentDocumentStatus;
import com.server.TIMS.student.repository.StudentDocumentQueueProjection;
import com.server.TIMS.student.repository.StudentDocumentRepository;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class StudentDocumentService {
    private final StudentDocumentRepository documents;
    private final StudentRepository students;
    private final CurrentStudentProvider currentStudent;
    private final DocumentStorageService documentStorage;
    private final AuditService auditService;

    public StudentDocumentService(StudentDocumentRepository documents, StudentRepository students,
                                  CurrentStudentProvider currentStudent,
                                  DocumentStorageService documentStorage, AuditService auditService) {
        this.documents = documents;
        this.students = students;
        this.currentStudent = currentStudent;
        this.documentStorage = documentStorage;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<StudentDocumentDtos.Response> search(String query, StudentDocumentStatus status, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return documents.searchQueue(institutionId, status, clean(query), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<StudentDocumentDtos.Response> myDocuments(Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return documents.findStudentDocuments(institutionId, student.getId(), pageable).map(this::toResponse);
    }

    @Transactional
    public StudentDocumentDtos.Response upload(String studentNumber, String name, MultipartFile upload) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String normalizedStudentNumber = studentNumber == null ? "" : studentNumber.trim();
        if (normalizedStudentNumber.isBlank() || normalizedStudentNumber.length() > 30) {
            throw new IllegalArgumentException("A valid student number is required");
        }
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(
                normalizedStudentNumber, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        return upload(student, name, upload, institutionId, actorId);
    }

    @Transactional
    public StudentDocumentDtos.Response uploadForCurrentStudent(String name, MultipartFile upload) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return upload(student, name, upload, institutionId, actorId());
    }

    private StudentDocumentDtos.Response upload(Student student, String name, MultipartFile upload,
                                                 UUID institutionId, UUID actorId) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isBlank() || normalizedName.length() > 100) {
            throw new IllegalArgumentException("Document name must contain 1 to 100 characters");
        }
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        StudentDocument document = new StudentDocument(student.getId(), normalizedName, stored.fileName(),
            stored.key(), stored.secureUrl(), stored.publicId(), stored.resourceType(), stored.format(),
            stored.version(), stored.contentType(), stored.size(), actorId);
        document.assignInstitutionId(institutionId);
        documents.save(document);
        auditService.record(actorId, "STUDENT_DOCUMENT_UPLOAD", "STUDENT_DOCUMENT",
            document.getId().toString(), normalizedName);
        return toResponse(document, student);
    }

    @Transactional(readOnly = true)
    public StudentDocumentDtos.FileResponse file(UUID documentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentDocument document = documents.findByIdAndInstitutionId(documentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student document not found"));
        return file(document);
    }

    @Transactional(readOnly = true)
    public StudentDocumentDtos.FileResponse myFile(UUID documentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        StudentDocument document = documents.findByIdAndInstitutionId(documentId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Student document not found"));
        return file(document);
    }

    private StudentDocumentDtos.FileResponse file(StudentDocument document) {
        byte[] content = documentStorage.retrieve(document.getStorageKey(), document.getCloudinaryPublicId(),
            document.getCloudinaryResourceType(), document.getCloudinaryFormat(), document.getCloudinaryVersion());
        return new StudentDocumentDtos.FileResponse(content, document.getFileName(),
            document.getContentType(), content.length);
    }

    @Transactional
    public StudentDocumentDtos.Response review(UUID documentId, StudentDocumentDtos.ReviewRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID reviewerId = actorId();
        if (request.status() != StudentDocumentStatus.VERIFIED && request.status() != StudentDocumentStatus.REJECTED) {
            throw new IllegalArgumentException("A document review must verify or reject the document");
        }
        String note = clean(request.note());
        StudentDocument document = documents.findByIdAndInstitutionIdForUpdate(documentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student document not found"));
        document.review(request.status(), reviewerId, note);
        auditService.record(reviewerId, request.status() == StudentDocumentStatus.VERIFIED
                ? "STUDENT_DOCUMENT_VERIFIED" : "STUDENT_DOCUMENT_REJECTED",
            "STUDENT_DOCUMENT", documentId.toString(), document.getName());
        return toResponse(document);
    }

    private StudentDocumentDtos.Response toResponse(StudentDocumentQueueProjection row) {
        return new StudentDocumentDtos.Response(row.getId(), row.getStudentId(), row.getStudentNumber(),
            row.getStudentName(), row.getName(), row.getFileName(), row.getContentType(), row.getFileSize(),
            row.getStatus(), row.getUploadedBy(), row.getUploadedAt(), row.getReviewedBy(),
            row.getReviewedAt(), row.getReviewNote());
    }

    private StudentDocumentDtos.Response toResponse(StudentDocument document) {
        Student student = students.findByIdAndInstitutionId(document.getStudentId(), document.getInstitutionId())
            .orElseThrow(() -> new IllegalStateException("Student document references a missing student"));
        return toResponse(document, student);
    }

    private StudentDocumentDtos.Response toResponse(StudentDocument document, Student student) {
        return new StudentDocumentDtos.Response(document.getId(), student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), document.getName(), document.getFileName(),
            document.getContentType(), document.getFileSize(), document.getStatus(), document.getUploadedBy(),
            document.getUploadedAt(), document.getReviewedBy(), document.getReviewedAt(), document.getReviewNote());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated student-document actor is required");
    }
}
