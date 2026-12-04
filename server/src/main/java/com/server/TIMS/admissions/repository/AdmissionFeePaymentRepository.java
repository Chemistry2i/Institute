package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionFeePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AdmissionFeePaymentRepository extends JpaRepository<AdmissionFeePayment, UUID> {
    boolean existsByInstitutionIdAndPaymentReference(UUID institutionId, String paymentReference);
    boolean existsByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
