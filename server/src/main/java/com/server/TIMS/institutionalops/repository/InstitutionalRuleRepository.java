package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.InstitutionalRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionalRuleRepository extends JpaRepository<InstitutionalRule, UUID> {
    Optional<InstitutionalRule> findByInstitutionId(UUID institutionId);
}
