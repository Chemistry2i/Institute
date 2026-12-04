package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.RegistrationAmendment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationAmendmentRepository extends JpaRepository<RegistrationAmendment, UUID> {
    List<RegistrationAmendment> findAllByInstitutionIdAndStudentRegistrationIdOrderByRequestedAtDesc(
            UUID institutionId, UUID studentRegistrationId);
    List<RegistrationAmendment> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    List<RegistrationAmendment> findAllByInstitutionIdAndAmendmentType(UUID institutionId, String amendmentType);
    Optional<RegistrationAmendment> findByInstitutionIdAndStudentRegistrationIdAndAmendmentTypeAndStatus(
            UUID institutionId, UUID studentRegistrationId, String amendmentType, String status);
}