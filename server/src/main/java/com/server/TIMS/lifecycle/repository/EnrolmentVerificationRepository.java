package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.EnrolmentVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrolmentVerificationRepository extends JpaRepository<EnrolmentVerification, UUID> {
    List<EnrolmentVerification> findAllByInstitutionIdOrderByStudentIdAsc(UUID institutionId);
    Optional<EnrolmentVerification> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<EnrolmentVerification> findByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
}
