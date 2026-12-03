package com.server.TIMS.welfare.repository;

import com.server.TIMS.welfare.domain.WelfareFollowUp;
import com.server.TIMS.welfare.domain.WelfareFollowUpStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WelfareFollowUpRepository extends JpaRepository<WelfareFollowUp, UUID> {
    List<WelfareFollowUp> findAllByInstitutionIdOrderByDueOnAsc(UUID institutionId);
    List<WelfareFollowUp> findAllByInstitutionIdAndCaseIdInOrderByDueOnAsc(
        UUID institutionId, List<UUID> caseIds);
    long countByInstitutionIdAndStatus(UUID institutionId, WelfareFollowUpStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select followUp from WelfareFollowUp followUp where followUp.id = :id and followUp.institutionId = :institutionId")
    Optional<WelfareFollowUp> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
