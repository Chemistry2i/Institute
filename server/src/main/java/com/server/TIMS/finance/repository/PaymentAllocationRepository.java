package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.*;

public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation,UUID>{
    interface InvoiceAllocatedAmount {
        UUID getInvoiceId();
        BigDecimal getAllocatedAmount();
    }

    interface PaymentAllocatedAmount {
        UUID getPaymentId();
        BigDecimal getAllocatedAmount();
    }

    List<PaymentAllocation> findAllByInstitutionIdAndPaymentId(UUID institutionId,UUID paymentId);
    List<PaymentAllocation> findAllByInstitutionIdAndInvoiceId(UUID institutionId,UUID invoiceId);
    List<PaymentAllocation> findAllByInstitutionIdAndInvoiceIdIn(UUID institutionId,Collection<UUID> invoiceIds);
    List<PaymentAllocation> findAllByInstitutionIdOrderByAllocatedAtDesc(UUID institutionId);

    @Query("select allocation.invoiceId as invoiceId, sum(allocation.amount) as allocatedAmount "
        + "from PaymentAllocation allocation where allocation.institutionId = :institutionId "
        + "and allocation.invoiceId in :invoiceIds group by allocation.invoiceId")
    List<InvoiceAllocatedAmount> sumByInstitutionIdAndInvoiceIdIn(
        @Param("institutionId") UUID institutionId, @Param("invoiceIds") Collection<UUID> invoiceIds);

    @Query("select allocation.paymentId as paymentId, sum(allocation.amount) as allocatedAmount "
        + "from PaymentAllocation allocation where allocation.institutionId = :institutionId "
        + "and allocation.paymentId in :paymentIds group by allocation.paymentId")
    List<PaymentAllocatedAmount> sumByInstitutionIdAndPaymentIdIn(
        @Param("institutionId") UUID institutionId, @Param("paymentIds") Collection<UUID> paymentIds);
}
