package com.server.TIMS.student.application;

import com.server.TIMS.documents.application.DocumentTemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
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
    public Path issuedFile(UUID issuedDocumentId) {
        return documents.issuedFileForStudent(issuedDocumentId, currentStudent.currentStudent().getId());
    }
}
