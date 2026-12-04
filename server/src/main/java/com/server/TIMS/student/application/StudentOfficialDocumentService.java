package com.server.TIMS.student.application;

import com.server.TIMS.documents.application.DocumentTemplateService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.documents.api.DocumentDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StudentOfficialDocumentService {
    private final CurrentStudentProvider currentStudent;
    private final DocumentTemplateService documents;

    public StudentOfficialDocumentService(CurrentStudentProvider currentStudent,
                                          DocumentTemplateService documents) {
        this.currentStudent = currentStudent;
        this.documents = documents;
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile issuedFile(UUID issuedDocumentId) {
        return documents.issuedFileForStudent(issuedDocumentId, currentStudent.currentStudent().getId());
    }

    @Transactional(readOnly = true)
    public DocumentDtos.VerificationResponse verify(UUID issuedDocumentId) {
        return documents.verifyForStudent(issuedDocumentId, currentStudent.currentStudent().getId());
    }
}
