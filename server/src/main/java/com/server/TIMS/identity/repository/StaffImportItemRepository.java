package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffImportItem;
import com.server.TIMS.identity.domain.StaffImportItemStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffImportItemRepository extends JpaRepository<StaffImportItem, UUID> {
    List<StaffImportItem> findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(
        UUID institutionId, UUID batchId);
    long countByInstitutionIdAndBatchIdAndStatus(
        UUID institutionId, UUID batchId, StaffImportItemStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select item from StaffImportItem item
        where item.id = :id and item.institutionId = :institutionId and item.batchId = :batchId
        """)
    Optional<StaffImportItem> findByIdAndInstitutionIdAndBatchIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId,
        @Param("batchId") UUID batchId);
}
