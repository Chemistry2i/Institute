package com.server.TIMS.learning.repository;

import com.server.TIMS.learning.domain.VideoConferenceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository("learningVideoConferenceSessionRepository")
public interface VideoConferenceSessionRepository extends JpaRepository<VideoConferenceSession, UUID> {
    List<VideoConferenceSession> findByInstitutionIdAndOfferingIdOrderByScheduledStartDesc(UUID institutionId, UUID offeringId);
    List<VideoConferenceSession> findByInstitutionIdAndStatusOrderByScheduledStartAsc(UUID institutionId, String status);
    List<VideoConferenceSession> findByInstitutionIdOrderByScheduledStartDesc(UUID institutionId);
    Optional<VideoConferenceSession> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
