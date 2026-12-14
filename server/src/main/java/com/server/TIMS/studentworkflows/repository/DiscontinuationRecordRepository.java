package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.DiscontinuationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiscontinuationRecordRepository extends JpaRepository<DiscontinuationRecord, UUID> {
    List<DiscontinuationRecord> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<DiscontinuationRecord> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<DiscontinuationRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
