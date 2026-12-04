package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationScheduleRepository extends JpaRepository<ExaminationSchedule, UUID> {
    Optional<ExaminationSchedule> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<ExaminationSchedule> findAllByInstitutionIdAndExaminationSessionIdOrderByScheduledStartAsc(
            UUID institutionId, UUID examinationSessionId);
    List<ExaminationSchedule> findAllByInstitutionIdAndCourseUnitId(UUID institutionId, UUID courseUnitId);
    List<ExaminationSchedule> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<ExaminationSchedule> findByInstitutionIdAndExaminationSessionIdAndCourseUnitId(
            UUID institutionId, UUID examinationSessionId, UUID courseUnitId);
    List<ExaminationSchedule> findAllByInstitutionIdAndVenueIdAndScheduledStartBetween(
            UUID institutionId, UUID venueId, java.time.LocalDateTime start, java.time.LocalDateTime end);
}