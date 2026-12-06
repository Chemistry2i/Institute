package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentPlanInstalmentRepository extends JpaRepository<PaymentPlanInstalment, UUID> {
    List<PaymentPlanInstalment> findAllByInstitutionIdAndPaymentPlanIdOrderByInstalmentNumberAsc(UUID institutionId, UUID paymentPlanId);
    Optional<PaymentPlanInstalment> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Query("select instalment.paymentPlanId from PaymentPlanInstalment instalment where instalment.id = :id and instalment.institutionId = :institutionId")
    Optional<UUID> findPaymentPlanIdByIdAndInstitutionId(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select instalment from PaymentPlanInstalment instalment where instalment.id = :id and instalment.institutionId = :institutionId")
    Optional<PaymentPlanInstalment> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select instalment from PaymentPlanInstalment instalment where instalment.institutionId = :institutionId and instalment.paymentReceiptId = :paymentReceiptId")
    Optional<PaymentPlanInstalment> findByInstitutionIdAndPaymentReceiptIdForUpdate(
        @Param("institutionId") UUID institutionId, @Param("paymentReceiptId") UUID paymentReceiptId);
    Optional<PaymentPlanInstalment> findByInstitutionIdAndPaymentReceiptId(UUID institutionId, UUID paymentReceiptId);
    boolean existsByInstitutionIdAndPaymentReceiptId(UUID institutionId, UUID paymentReceiptId);
}
