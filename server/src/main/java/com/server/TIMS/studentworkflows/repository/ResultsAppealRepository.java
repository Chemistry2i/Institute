package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ResultsAppeal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResultsAppealRepository extends JpaRepository<ResultsAppeal, UUID> {
    List<ResultsAppeal> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResultsAppeal> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<ResultsAppeal> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
