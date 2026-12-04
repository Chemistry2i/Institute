package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.AlumniConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlumniConfirmationRepository extends JpaRepository<AlumniConfirmation, UUID> {
    List<AlumniConfirmation> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<AlumniConfirmation> findAllByInstitutionIdAndAlumniProfileId(UUID institutionId, UUID alumniProfileId);
    List<AlumniConfirmation> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<AlumniConfirmation> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<AlumniConfirmation> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}