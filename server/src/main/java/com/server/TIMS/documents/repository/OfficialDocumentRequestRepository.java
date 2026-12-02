package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentRequestStatus;
import com.server.TIMS.documents.domain.OfficialDocumentRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface OfficialDocumentRequestRepository extends JpaRepository<OfficialDocumentRequest, UUID> {
    Page<OfficialDocumentRequest> findAllByInstitutionIdAndStudentIdOrderByRequestedAtDesc(
        UUID institutionId, UUID studentId, Pageable pageable);

    Page<OfficialDocumentRequest> findAllByInstitutionIdAndStatusOrderByRequestedAtAsc(
        UUID institutionId, DocumentRequestStatus status, Pageable pageable);

    boolean existsByInstitutionIdAndStudentIdAndTemplateIdAndStatus(
        UUID institutionId, UUID studentId, UUID templateId, DocumentRequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select request from OfficialDocumentRequest request
        where request.id = :id and request.institutionId = :institutionId
        """)
    java.util.Optional<OfficialDocumentRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
