package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.MaintenanceWindow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaintenanceWindowRepository extends JpaRepository<MaintenanceWindow, UUID> {
    List<MaintenanceWindow> findTop100ByInstitutionIdOrderByStartsAtDesc(UUID institutionId);
    List<MaintenanceWindow> findAllByInstitutionIdAndPublishedTrueAndCancelledAtIsNullAndStartsAtLessThanEqualAndEndsAtAfterOrderByStartsAtAsc(
        UUID institutionId, Instant nowForStart, Instant nowForEnd);
    Optional<MaintenanceWindow> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
