package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffDisciplinaryHearing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffDisciplinaryHearingRepository extends JpaRepository<StaffDisciplinaryHearing, UUID> {
    List<StaffDisciplinaryHearing> findAllByInstitutionIdAndCaseIdOrderByHearingDateAsc(UUID institutionId, UUID caseId);
}
