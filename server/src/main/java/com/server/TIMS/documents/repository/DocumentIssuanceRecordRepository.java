package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentIssuanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentIssuanceRecordRepository extends JpaRepository<DocumentIssuanceRecord, UUID> {
    List<DocumentIssuanceRecord> findAllByInstitutionIdAndDocumentId(UUID institutionId, UUID documentId);
    List<DocumentIssuanceRecord> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<DocumentIssuanceRecord> findAllByInstitutionIdAndIssuedBy(UUID institutionId, UUID issuedBy);
    List<DocumentIssuanceRecord> findAllByInstitutionIdAndDocumentType(UUID institutionId, String documentType);
}