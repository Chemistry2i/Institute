package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.TutorSupportFollowUp;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorSupportFollowUpRepository extends JpaRepository<TutorSupportFollowUp, UUID> {
    List<TutorSupportFollowUp> findAllByInstitutionIdAndTutorAccountIdAndGroupAssignmentIdInOrderByCreatedAtDesc(
        UUID institutionId, UUID tutorAccountId, List<UUID> groupAssignmentIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select followUp from TutorSupportFollowUp followUp
        where followUp.id = :id
          and followUp.institutionId = :institutionId
          and followUp.tutorAccountId = :tutorAccountId
        """)
    Optional<TutorSupportFollowUp> findByIdForTutorUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId,
        @Param("tutorAccountId") UUID tutorAccountId);
}
