package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.StaffDevelopmentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffDevelopmentRecordRepository extends JpaRepository<StaffDevelopmentRecord, UUID> {
    List<StaffDevelopmentRecord> findAllByInstitutionIdOrderByStartsOnDesc(UUID institutionId);
    Optional<StaffDevelopmentRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
