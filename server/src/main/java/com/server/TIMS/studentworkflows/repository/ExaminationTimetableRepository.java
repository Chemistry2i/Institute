package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ExaminationTimetable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationTimetableRepository extends JpaRepository<ExaminationTimetable, UUID> {
    List<ExaminationTimetable> findByInstitutionIdOrderByExamDateAsc(UUID institutionId);
    Optional<ExaminationTimetable> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
