package com.server.TIMS.accommodation.repository;

import com.server.TIMS.accommodation.domain.MaintenanceRequest;
import com.server.TIMS.accommodation.domain.MaintenanceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, UUID> {
    List<MaintenanceRequest> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<MaintenanceRequest> findAllByInstitutionIdAndRoomIdInOrderByCreatedAtDesc(
        UUID institutionId, List<UUID> roomIds);
    Optional<MaintenanceRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
    long countByInstitutionIdAndStatusIn(UUID institutionId, List<MaintenanceStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from MaintenanceRequest request where request.id = :id and request.institutionId = :institutionId")
    Optional<MaintenanceRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
