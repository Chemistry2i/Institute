package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.RegistrationConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationConfirmationRepository extends JpaRepository<RegistrationConfirmation, UUID> {
    List<RegistrationConfirmation> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<RegistrationConfirmation> findAllByInstitutionIdAndRegistrationId(UUID institutionId, UUID registrationId);
    List<RegistrationConfirmation> findAllByInstitutionIdAndRegistrationType(UUID institutionId, String registrationType);
    List<RegistrationConfirmation> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<RegistrationConfirmation> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<RegistrationConfirmation> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}