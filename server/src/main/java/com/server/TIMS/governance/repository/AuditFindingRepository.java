package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AuditFinding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditFindingRepository extends JpaRepository<AuditFinding, UUID> {
    List<AuditFinding> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<AuditFinding> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
