package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.ExamScriptCode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamScriptCodeRepository extends JpaRepository<ExamScriptCode, UUID> {
    List<ExamScriptCode> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ExamScriptCode> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndScriptCode(UUID institutionId, String scriptCode);
}
