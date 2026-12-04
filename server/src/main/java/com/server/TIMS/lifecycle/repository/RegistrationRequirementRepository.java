package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.RegistrationRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationRequirementRepository extends JpaRepository<RegistrationRequirement, UUID> {
    List<RegistrationRequirement> findAllByInstitutionIdOrderByUpdatedAtDesc(UUID institutionId);
    Optional<RegistrationRequirement> findByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
}
