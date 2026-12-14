package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.SupplementaryExamination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplementaryExaminationRepository extends JpaRepository<SupplementaryExamination, UUID> {
    List<SupplementaryExamination> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<SupplementaryExamination> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<SupplementaryExamination> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
