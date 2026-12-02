package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentImportItem;
import com.server.TIMS.student.domain.StudentImportItemStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentImportItemRepository extends JpaRepository<StudentImportItem, UUID> {
    List<StudentImportItem> findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(UUID institutionId, UUID batchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from StudentImportItem item where item.id = :id and item.institutionId = :institutionId")
    Optional<StudentImportItem> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    long countByInstitutionIdAndBatchIdAndStatus(UUID institutionId, UUID batchId, StudentImportItemStatus status);
}
