package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentLifecycleRequest;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentLifecycleRequestRepository extends JpaRepository<StudentLifecycleRequest, UUID> {
    long countByInstitutionIdAndStatus(UUID institutionId, StudentLifecycleStatus status);
    @Query("""
        select request from StudentLifecycleRequest request
        where request.institutionId = :institutionId
          and (:status is null or request.status = :status)
          and exists (
              select student.id from Student student
              where student.id = request.studentId and student.institutionId = :institutionId
                and student.programmeId in :programmeIds
          )
        order by request.requestedAt desc
        """)
    List<StudentLifecycleRequest> findAllByInstitutionIdAndProgrammeIdInAndStatus(
        @Param("institutionId") UUID institutionId,
        @Param("programmeIds") java.util.Collection<UUID> programmeIds,
        @Param("status") StudentLifecycleStatus status);

    @Query("""
        select count(request) from StudentLifecycleRequest request
        where request.institutionId = :institutionId and request.status = :status
          and exists (
              select student.id from Student student
              where student.id = request.studentId and student.institutionId = :institutionId
                and student.programmeId in :programmeIds
          )
        """)
    long countByInstitutionIdAndProgrammeIdInAndStatus(
        @Param("institutionId") UUID institutionId,
        @Param("programmeIds") java.util.Collection<UUID> programmeIds,
        @Param("status") StudentLifecycleStatus status);

    Optional<StudentLifecycleRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<StudentLifecycleRequest> findByInstitutionIdAndIdempotencyKey(UUID institutionId, String idempotencyKey);
    Optional<StudentLifecycleRequest> findTopByInstitutionIdAndStudentIdAndRequestTypeOrderByRequestedAtDesc(
        UUID institutionId, UUID studentId, StudentLifecycleType requestType);
    List<StudentLifecycleRequest> findAllByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    List<StudentLifecycleRequest> findAllByInstitutionIdAndStatusOrderByRequestedAtDesc(UUID institutionId, StudentLifecycleStatus status);
    boolean existsByInstitutionIdAndStudentIdAndStatus(UUID institutionId, UUID studentId, StudentLifecycleStatus status);
    boolean existsByInstitutionIdAndStudentIdAndRequestTypeAndStatus(
        UUID institutionId, UUID studentId, StudentLifecycleType requestType, StudentLifecycleStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from StudentLifecycleRequest request where request.id = :id and request.institutionId = :institutionId")
    Optional<StudentLifecycleRequest> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
