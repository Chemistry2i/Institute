package com.server.TIMS.welfare.repository;

import com.server.TIMS.welfare.domain.WelfareCase;
import com.server.TIMS.welfare.domain.WelfarePriority;
import com.server.TIMS.welfare.domain.WelfareCaseStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WelfareCaseRepository extends JpaRepository<WelfareCase, UUID> {
    List<WelfareCase> findAllByInstitutionIdOrderByUpdatedAtDesc(UUID institutionId);
    List<WelfareCase> findAllByInstitutionIdAndAssignedStaffIdOrderByUpdatedAtDesc(
        UUID institutionId, UUID assignedStaffId);
    List<WelfareCase> findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
        UUID institutionId, UUID studentId);
    long countByInstitutionIdAndStatus(UUID institutionId, WelfareCaseStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select welfareCase from WelfareCase welfareCase
        where welfareCase.status in :statuses and welfareCase.priority <> :urgent
          and welfareCase.updatedAt < :before
        order by welfareCase.updatedAt asc
        """)
    List<WelfareCase> findEscalationCandidates(@Param("statuses") Collection<WelfareCaseStatus> statuses,
        @Param("urgent") WelfarePriority urgent, @Param("before") Instant before, Pageable pageable);
    Optional<WelfareCase> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select welfareCase from WelfareCase welfareCase where welfareCase.id = :id and welfareCase.institutionId = :institutionId")
    Optional<WelfareCase> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
