package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AcademicRiskRegister;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicRiskRegisterRepository extends JpaRepository<AcademicRiskRegister, UUID> {
    List<AcademicRiskRegister> findAllByInstitutionIdOrderByIdentifiedOnDesc(UUID institutionId);
    Optional<AcademicRiskRegister> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
