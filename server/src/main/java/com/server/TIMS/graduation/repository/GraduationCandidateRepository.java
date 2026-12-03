package com.server.TIMS.graduation.repository;

import com.server.TIMS.graduation.domain.GraduationCandidate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraduationCandidateRepository extends JpaRepository<GraduationCandidate, UUID> {
    List<GraduationCandidate> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<GraduationCandidate> findByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    Optional<GraduationCandidate> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndCeremonyIdAndSeatNumberAndIdNot(
        UUID institutionId, UUID ceremonyId, String seatNumber, UUID candidateId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select candidate from GraduationCandidate candidate where candidate.id = :id and candidate.institutionId = :institutionId")
    Optional<GraduationCandidate> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select candidate from GraduationCandidate candidate where candidate.studentId = :studentId and candidate.institutionId = :institutionId")
    Optional<GraduationCandidate> findByInstitutionIdAndStudentIdForUpdate(
        @Param("institutionId") UUID institutionId, @Param("studentId") UUID studentId);
}
