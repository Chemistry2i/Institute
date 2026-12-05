package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CertificateRepository extends JpaRepository<Certificate, UUID> {
    List<Certificate> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<Certificate> findAllByInstitutionIdAndGraduationCeremonyId(UUID institutionId, UUID graduationCeremonyId);
    List<Certificate> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<Certificate> findAllByInstitutionIdAndCertificateType(UUID institutionId, String certificateType);
    List<Certificate> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<Certificate> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<Certificate> findByVerificationCode(String verificationCode);
    Optional<Certificate> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
    Optional<Certificate> findByIdAndInstitutionId(UUID id, UUID institutionId);
}