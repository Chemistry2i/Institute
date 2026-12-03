package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.InternshipPlacement;
import com.server.TIMS.internship.domain.InternshipPlacementStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InternshipPlacementRepository extends JpaRepository<InternshipPlacement, UUID> {
    List<InternshipPlacement> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<InternshipPlacement> findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
        UUID institutionId, UUID studentId);
    List<InternshipPlacement> findAllByInstitutionIdAndFacultySupervisorIdOrderByCreatedAtDesc(
        UUID institutionId, UUID supervisorId);
    Optional<InternshipPlacement> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndStudentIdAndAcademicPeriodId(UUID institutionId, UUID studentId, UUID periodId);
    long countByInstitutionIdAndStatus(UUID institutionId, InternshipPlacementStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select placement from InternshipPlacement placement where placement.id = :id and placement.institutionId = :institutionId")
    Optional<InternshipPlacement> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
