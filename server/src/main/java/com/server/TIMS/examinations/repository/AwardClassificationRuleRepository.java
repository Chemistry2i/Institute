package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.AwardClassificationRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AwardClassificationRuleRepository extends JpaRepository<AwardClassificationRule, UUID> {
    List<AwardClassificationRule> findAllByInstitutionIdAndProgrammeIdOrderByMinimumCgpaAsc(
        UUID institutionId, UUID programmeId);
    void deleteAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
}
