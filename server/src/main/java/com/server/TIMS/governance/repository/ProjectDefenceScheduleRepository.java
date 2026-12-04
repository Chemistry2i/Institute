package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ProjectDefenceSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProjectDefenceScheduleRepository extends JpaRepository<ProjectDefenceSchedule, UUID> {
    List<ProjectDefenceSchedule> findAllByInstitutionIdOrderByScheduledAtAsc(UUID institutionId);
}
