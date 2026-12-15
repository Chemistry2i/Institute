package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.AlumniCareerOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository("enterpriseAlumniCareerOutcomeRepository")
public interface AlumniCareerOutcomeRepository extends JpaRepository<AlumniCareerOutcome, UUID> {
    List<AlumniCareerOutcome> findByInstitutionIdAndAlumniIdOrderByRecordedAtDesc(UUID institutionId, UUID alumniId);
}
