package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ReportingRelationship;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReportingRelationshipRepository extends JpaRepository<ReportingRelationship, UUID> {
    List<ReportingRelationship> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ReportingRelationship> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
