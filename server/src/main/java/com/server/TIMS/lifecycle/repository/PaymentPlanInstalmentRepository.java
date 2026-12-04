package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentPlanInstalmentRepository extends JpaRepository<PaymentPlanInstalment, UUID> {
    List<PaymentPlanInstalment> findAllByInstitutionIdAndPaymentPlanIdOrderByInstalmentNumberAsc(UUID institutionId, UUID paymentPlanId);
    Optional<PaymentPlanInstalment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
