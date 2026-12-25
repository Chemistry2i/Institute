package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionFeeRefund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionFeeRefundRepository extends JpaRepository<AdmissionFeeRefund, UUID> {
    Optional<AdmissionFeeRefund> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AdmissionFeeRefund> findByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    List<AdmissionFeeRefund> findByInstitutionIdAndApplicationIdOrderByRequestedAtDesc(UUID institutionId, UUID applicationId);
    boolean existsByInstitutionIdAndPaymentReferenceAndStatusIn(
        UUID institutionId, String paymentReference, List<String> statuses);
}
