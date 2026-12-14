package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffTrainingRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffTrainingRecordRepository extends JpaRepository<StaffTrainingRecord, UUID> {
    List<StaffTrainingRecord> findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(UUID institutionId, UUID accountId);
    List<StaffTrainingRecord> findAllByInstitutionIdAndTrainingRequestId(UUID institutionId, UUID trainingRequestId);
}
