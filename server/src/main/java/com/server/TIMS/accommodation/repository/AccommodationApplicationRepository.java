package com.server.TIMS.accommodation.repository;

import com.server.TIMS.accommodation.domain.AccommodationApplication;
import com.server.TIMS.accommodation.domain.AccommodationApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccommodationApplicationRepository extends JpaRepository<AccommodationApplication, UUID> {
    List<AccommodationApplication> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<AccommodationApplication> findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
        UUID institutionId, UUID studentId);
    Optional<AccommodationApplication> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<AccommodationApplication> findByInstitutionIdAndStudentIdAndAcademicPeriodId(
        UUID institutionId, UUID studentId, UUID academicPeriodId);
    boolean existsByInstitutionIdAndStudentIdAndAcademicPeriodId(
        UUID institutionId, UUID studentId, UUID academicPeriodId);
    long countByInstitutionIdAndStatus(UUID institutionId, AccommodationApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from AccommodationApplication application where application.id = :id and application.institutionId = :institutionId")
    Optional<AccommodationApplication> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
