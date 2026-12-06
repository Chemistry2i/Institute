package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffContractRepository extends JpaRepository<StaffContract, UUID> {
    List<StaffContract> findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(UUID institutionId, UUID accountId);
    Optional<StaffContract> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndReferenceIgnoreCase(UUID institutionId, String reference);
}
