package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.PaymentAllocation; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation,UUID>{List<PaymentAllocation> findAllByInstitutionIdAndPaymentId(UUID institutionId,UUID paymentId); List<PaymentAllocation> findAllByInstitutionIdAndInvoiceId(UUID institutionId,UUID invoiceId); List<PaymentAllocation> findAllByInstitutionIdOrderByAllocatedAtDesc(UUID institutionId);}
