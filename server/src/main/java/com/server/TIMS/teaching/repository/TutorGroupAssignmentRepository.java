package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.TutorGroupAssignment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorGroupAssignmentRepository extends JpaRepository<TutorGroupAssignment, UUID> {
    Optional<TutorGroupAssignment> findByInstitutionIdAndGroupCodeAndTutorAccountIdAndStudentId(
        UUID institutionId, String groupCode, UUID tutorAccountId, UUID studentId);
    List<TutorGroupAssignment> findAllByInstitutionIdAndGroupCode(UUID institutionId, String groupCode);
    Optional<TutorGroupAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select assignment from TutorGroupAssignment assignment
        where assignment.id = :id and assignment.institutionId = :institutionId
        """)
    Optional<TutorGroupAssignment> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    Optional<TutorGroupAssignment> findByIdAndInstitutionIdAndTutorAccountIdAndActiveTrue(
        UUID id, UUID institutionId, UUID tutorAccountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select assignment from TutorGroupAssignment assignment
        where assignment.id = :id
          and assignment.institutionId = :institutionId
          and assignment.tutorAccountId = :tutorAccountId
          and assignment.active = true
        """)
    Optional<TutorGroupAssignment> findActiveByIdForTutorUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId,
        @Param("tutorAccountId") UUID tutorAccountId);
    List<TutorGroupAssignment> findAllByInstitutionIdOrderByGroupCodeAscGroupNameAsc(UUID institutionId);
    List<TutorGroupAssignment> findAllByInstitutionIdAndTutorAccountIdAndActiveTrueOrderByGroupCodeAscGroupNameAsc(
        UUID institutionId, UUID tutorAccountId);
}
