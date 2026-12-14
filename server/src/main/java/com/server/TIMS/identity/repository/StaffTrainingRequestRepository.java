package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffTrainingRequest;
import com.server.TIMS.identity.domain.TrainingRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffTrainingRequestRepository extends JpaRepository<StaffTrainingRequest, UUID> {
    Optional<StaffTrainingRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StaffTrainingRequest> findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(UUID institutionId, UUID accountId);
    List<StaffTrainingRequest> findAllByInstitutionIdAndStatusOrderByCreatedAtAsc(UUID institutionId, TrainingRequestStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StaffTrainingRequest r where r.id = :id and r.institutionId = :institutionId")
    Optional<StaffTrainingRequest> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
