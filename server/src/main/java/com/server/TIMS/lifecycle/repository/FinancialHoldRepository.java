package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.FinancialHold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancialHoldRepository extends JpaRepository<FinancialHold, UUID> {
    List<FinancialHold> findAllByInstitutionIdOrderByPlacedAtDesc(UUID institutionId);
    List<FinancialHold> findAllByInstitutionIdAndStudentIdAndActiveTrue(UUID institutionId, UUID studentId);
    Optional<FinancialHold> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
