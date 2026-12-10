package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionPaymentAttempt;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionPaymentAttemptRepository extends JpaRepository<AdmissionPaymentAttempt, UUID> {
    List<AdmissionPaymentAttempt> findByInstitutionIdAndApplicationIdAndStatusOrderByCreatedAtDesc(
        UUID institutionId, UUID applicationId, AdmissionPaymentAttemptStatus status);

    Optional<AdmissionPaymentAttempt> findByInstitutionIdAndApplicationIdAndPaymentReference(
        UUID institutionId, UUID applicationId, String paymentReference);

    Optional<AdmissionPaymentAttempt> findByPaymentReference(String paymentReference);

    Optional<AdmissionPaymentAttempt> findByInstitutionIdAndPaymentReference(
        UUID institutionId, String paymentReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select attempt from AdmissionPaymentAttempt attempt
        where attempt.institutionId = :institutionId and attempt.paymentReference = :paymentReference
        """)
    Optional<AdmissionPaymentAttempt> findForUpdate(@Param("institutionId") UUID institutionId,
                                                     @Param("paymentReference") String paymentReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select attempt from AdmissionPaymentAttempt attempt
        where attempt.institutionId = :institutionId and attempt.applicationId = :applicationId
          and attempt.status = :status
        """)
    List<AdmissionPaymentAttempt> findForUpdateByApplicationAndStatus(
        @Param("institutionId") UUID institutionId,
        @Param("applicationId") UUID applicationId,
        @Param("status") AdmissionPaymentAttemptStatus status);
}
