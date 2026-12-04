package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.GraduationLetter;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraduationLetterRepository extends JpaRepository<GraduationLetter, UUID> {
    List<GraduationLetter> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<GraduationLetter> findAllByInstitutionIdAndGraduationCeremonyId(UUID institutionId, UUID graduationCeremonyId);
    List<GraduationLetter> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<GraduationLetter> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<GraduationLetter> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<GraduationLetter> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}