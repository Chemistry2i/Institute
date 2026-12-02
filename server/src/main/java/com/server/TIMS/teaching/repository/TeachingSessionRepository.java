package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.TeachingSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeachingSessionRepository extends JpaRepository<TeachingSession, UUID> {
    Optional<TeachingSession> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<TeachingSession> findAllByInstitutionIdAndSessionDate(UUID institutionId, LocalDate date);
    List<TeachingSession> findAllByInstitutionId(UUID institutionId);
    List<TeachingSession> findAllByInstitutionIdAndIdIn(UUID institutionId, List<UUID> ids);
    List<TeachingSession> findAllByInstitutionIdAndLecturerIdAndSessionDate(
        UUID institutionId, UUID lecturerId, LocalDate sessionDate);
    List<TeachingSession> findAllByInstitutionIdAndOfferingIdInAndSessionDate(
        UUID institutionId, List<UUID> offeringIds, LocalDate sessionDate);
}
