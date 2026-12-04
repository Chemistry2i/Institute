package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.ResultsSlip;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResultsSlipRepository extends JpaRepository<ResultsSlip, UUID> {
    List<ResultsSlip> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<ResultsSlip> findAllByInstitutionIdAndExaminationSessionId(UUID institutionId, UUID examinationSessionId);
    List<ResultsSlip> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<ResultsSlip> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<ResultsSlip> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<ResultsSlip> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}