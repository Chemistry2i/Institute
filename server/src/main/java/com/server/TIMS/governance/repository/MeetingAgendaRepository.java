package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.MeetingAgenda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingAgendaRepository extends JpaRepository<MeetingAgenda, UUID> {
    List<MeetingAgenda> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<MeetingAgenda> findAllByInstitutionIdAndMeetingIdOrderBySortOrderAsc(UUID institutionId, UUID meetingId);
    Optional<MeetingAgenda> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
