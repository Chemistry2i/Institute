package com.server.TIMS.learning.repository;

import com.server.TIMS.learning.domain.LearningSubmission;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningSubmissionRepository extends JpaRepository<LearningSubmission, UUID> {
    List<LearningSubmission> findAllByInstitutionIdAndAssignmentIdOrderBySubmittedAtAsc(
        UUID institutionId, UUID assignmentId);
    List<LearningSubmission> findAllByInstitutionIdAndAssignmentIdInAndStudentId(
        UUID institutionId, Collection<UUID> assignmentIds, UUID studentId);
    Optional<LearningSubmission> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<LearningSubmission> findByInstitutionIdAndAssignmentIdAndStudentId(
        UUID institutionId, UUID assignmentId, UUID studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select submission from LearningSubmission submission where submission.id = :id and submission.institutionId = :institutionId")
    Optional<LearningSubmission> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    long countByInstitutionIdAndAssignmentId(UUID institutionId, UUID assignmentId);
    long countByInstitutionIdAndAssignmentIdAndGradedAtIsNotNull(UUID institutionId, UUID assignmentId);

    @Query("""
        select max(submission.score) from LearningSubmission submission
        where submission.institutionId = :institutionId and submission.assignmentId = :assignmentId
        """)
    BigDecimal maxScoreByInstitutionIdAndAssignmentId(
        @Param("institutionId") UUID institutionId, @Param("assignmentId") UUID assignmentId);
}
