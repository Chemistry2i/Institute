package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.RefundTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RefundTransactionRepository extends JpaRepository<RefundTransaction, UUID> {
    List<RefundTransaction> findAllByInstitutionIdAndRefundRequestIdOrderByProcessedAtDesc(
            UUID institutionId, UUID refundRequestId);
    List<RefundTransaction> findAllByInstitutionIdOrderByProcessedAtDesc(UUID institutionId);
}
