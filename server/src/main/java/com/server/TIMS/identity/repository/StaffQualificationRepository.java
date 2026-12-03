package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffQualification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffQualificationRepository extends JpaRepository<StaffQualification, UUID> {
    List<StaffQualification> findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(UUID institutionId, UUID accountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select qualification from StaffQualification qualification where qualification.id = :id and qualification.institutionId = :institutionId")
    Optional<StaffQualification> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
