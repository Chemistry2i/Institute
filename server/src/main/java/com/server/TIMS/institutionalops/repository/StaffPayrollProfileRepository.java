package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.StaffPayrollProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffPayrollProfileRepository extends JpaRepository<StaffPayrollProfile, UUID> {
    List<StaffPayrollProfile> findAllByInstitutionIdOrderByAccountIdAsc(UUID institutionId);
    List<StaffPayrollProfile> findAllByActiveTrue();
    List<StaffPayrollProfile> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
    Optional<StaffPayrollProfile> findByInstitutionIdAndAccountId(UUID institutionId, UUID accountId);
}
