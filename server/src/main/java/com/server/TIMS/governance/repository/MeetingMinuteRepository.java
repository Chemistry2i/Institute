package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.MeetingMinute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingMinuteRepository extends JpaRepository<MeetingMinute, UUID> {
    List<MeetingMinute> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<MeetingMinute> findAllByInstitutionIdAndMeetingIdOrderByCreatedAtDesc(UUID institutionId, UUID meetingId);
    Optional<MeetingMinute> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
