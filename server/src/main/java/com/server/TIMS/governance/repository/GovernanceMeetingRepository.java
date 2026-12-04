package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.GovernanceMeeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GovernanceMeetingRepository extends JpaRepository<GovernanceMeeting, UUID> {
    List<GovernanceMeeting> findAllByInstitutionIdOrderByScheduledAtDesc(UUID institutionId);
    Optional<GovernanceMeeting> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
