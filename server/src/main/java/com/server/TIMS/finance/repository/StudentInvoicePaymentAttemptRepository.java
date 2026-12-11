package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.StudentInvoicePaymentAttempt;
import com.server.TIMS.finance.domain.StudentInvoicePaymentAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentInvoicePaymentAttemptRepository extends JpaRepository<StudentInvoicePaymentAttempt, UUID> {
    List<StudentInvoicePaymentAttempt> findAllByInstitutionIdAndInvoiceIdAndStatusOrderByCreatedAtDesc(
        UUID institutionId, UUID invoiceId, StudentInvoicePaymentAttemptStatus status);

    Optional<StudentInvoicePaymentAttempt> findByInstitutionIdAndStudentIdAndPaymentReference(
        UUID institutionId, UUID studentId, String paymentReference);

    Optional<StudentInvoicePaymentAttempt> findByPaymentReference(String paymentReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select attempt from StudentInvoicePaymentAttempt attempt
        where attempt.institutionId = :institutionId and attempt.paymentReference = :paymentReference
        """)
    Optional<StudentInvoicePaymentAttempt> findForUpdate(
        @Param("institutionId") UUID institutionId, @Param("paymentReference") String paymentReference);
}
