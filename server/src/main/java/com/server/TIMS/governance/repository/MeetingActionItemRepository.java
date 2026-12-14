package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.MeetingActionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingActionItemRepository extends JpaRepository<MeetingActionItem, UUID> {
    List<MeetingActionItem> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<MeetingActionItem> findAllByInstitutionIdAndMeetingIdOrderByCreatedAtDesc(UUID institutionId, UUID meetingId);
    Optional<MeetingActionItem> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
