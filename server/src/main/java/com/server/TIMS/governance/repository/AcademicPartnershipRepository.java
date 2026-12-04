package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AcademicPartnership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AcademicPartnershipRepository extends JpaRepository<AcademicPartnership, UUID> {
    List<AcademicPartnership> findAllByInstitutionIdOrderByStartsOnDesc(UUID institutionId);
}
