package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionIntake;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AdmissionIntakeRepository extends JpaRepository<AdmissionIntake, UUID> {
    boolean existsByInstitutionIdAndNameIgnoreCase(UUID institutionId, String name);
    boolean existsByInstitutionIdAndNameIgnoreCaseAndIdNot(UUID institutionId, String name, UUID id);
    java.util.Optional<AdmissionIntake> findByIdAndInstitutionId(UUID id, UUID institutionId);
    java.util.Optional<AdmissionIntake> findByInstitutionIdAndNameIgnoreCase(UUID institutionId, String name);
    List<AdmissionIntake> findByInstitutionIdAndActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(
        UUID institutionId, LocalDate opensOn, LocalDate closesOn);
    List<AdmissionIntake> findAllByInstitutionIdOrderByOpensOnDesc(UUID institutionId);
}
