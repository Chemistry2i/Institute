package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.MeetingAttendee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingAttendeeRepository extends JpaRepository<MeetingAttendee, UUID> {
    List<MeetingAttendee> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<MeetingAttendee> findAllByInstitutionIdAndMeetingId(UUID institutionId, UUID meetingId);
    Optional<MeetingAttendee> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
