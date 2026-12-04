package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffImportBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffImportBatchRepository extends JpaRepository<StaffImportBatch, UUID> {
    Optional<StaffImportBatch> findByInstitutionIdAndIdempotencyKey(UUID institutionId, String idempotencyKey);
    List<StaffImportBatch> findTop50ByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<StaffImportBatch> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select batch from StaffImportBatch batch where batch.id = :id and batch.institutionId = :institutionId")
    Optional<StaffImportBatch> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
