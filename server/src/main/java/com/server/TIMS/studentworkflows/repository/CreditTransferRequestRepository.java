package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.CreditTransferRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreditTransferRequestRepository extends JpaRepository<CreditTransferRequest, UUID> {
    List<CreditTransferRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<CreditTransferRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<CreditTransferRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
