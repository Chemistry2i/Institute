package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.CurriculumItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CurriculumItemRepository extends JpaRepository<CurriculumItem, UUID> {
    List<CurriculumItem> findAllByInstitutionIdAndCurriculumId(UUID institutionId, UUID curriculumId);
    void deleteAllByInstitutionIdAndCurriculumId(UUID institutionId, UUID curriculumId);
}
