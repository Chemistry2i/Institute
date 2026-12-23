package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.SupervisorAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SupervisorAssignmentRepository extends JpaRepository<SupervisorAssignment, UUID> {
    List<SupervisorAssignment> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
