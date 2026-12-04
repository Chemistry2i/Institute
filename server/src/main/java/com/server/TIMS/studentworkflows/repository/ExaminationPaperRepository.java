package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ExaminationPaper;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationPaperRepository extends JpaRepository<ExaminationPaper, UUID> {
    List<ExaminationPaper> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ExaminationPaper> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
