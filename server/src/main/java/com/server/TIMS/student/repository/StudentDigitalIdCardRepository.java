package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentDigitalIdCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StudentDigitalIdCardRepository extends JpaRepository<StudentDigitalIdCard, UUID> {
    Optional<StudentDigitalIdCard> findFirstByInstitutionIdAndStudentIdAndStatusOrderByIssuedAtDesc(
        UUID institutionId, UUID studentId, String status);
    Optional<StudentDigitalIdCard> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
}
