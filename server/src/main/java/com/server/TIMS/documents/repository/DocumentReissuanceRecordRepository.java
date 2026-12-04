package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentReissuanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentReissuanceRecordRepository extends JpaRepository<DocumentReissuanceRecord, UUID> {
    List<DocumentReissuanceRecord> findAllByInstitutionIdAndOriginalDocumentId(UUID institutionId, UUID originalDocumentId);
    List<DocumentReissuanceRecord> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<DocumentReissuanceRecord> findAllByInstitutionIdAndReissuedBy(UUID institutionId, UUID reissuedBy);
    List<DocumentReissuanceRecord> findAllByInstitutionIdAndOriginalDocumentType(UUID institutionId, String originalDocumentType);
}