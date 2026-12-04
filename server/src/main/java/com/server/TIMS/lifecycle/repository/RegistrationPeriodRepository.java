package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.RegistrationPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationPeriodRepository extends JpaRepository<RegistrationPeriod, UUID> {
    List<RegistrationPeriod> findByInstitutionIdOrderByOpensOnDesc(UUID institutionId);
    Optional<RegistrationPeriod> findFirstByInstitutionIdAndAcademicPeriodIdAndActiveTrue(UUID institutionId, UUID academicPeriodId);
    Optional<RegistrationPeriod> findFirstByInstitutionIdAndAcademicPeriodId(
        UUID institutionId, UUID academicPeriodId);
    Optional<RegistrationPeriod> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
