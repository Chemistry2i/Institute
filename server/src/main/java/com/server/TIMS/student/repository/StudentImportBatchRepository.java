package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentImportBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentImportBatchRepository extends JpaRepository<StudentImportBatch, UUID> {
    Optional<StudentImportBatch> findByInstitutionIdAndIdempotencyKey(UUID institutionId, String idempotencyKey);
    Optional<StudentImportBatch> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StudentImportBatch> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select batch from StudentImportBatch batch where batch.id = :id and batch.institutionId = :institutionId")
    Optional<StudentImportBatch> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
