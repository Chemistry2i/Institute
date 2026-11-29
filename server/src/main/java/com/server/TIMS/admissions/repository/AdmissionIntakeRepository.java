package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionIntake;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AdmissionIntakeRepository extends JpaRepository<AdmissionIntake, UUID> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
    List<AdmissionIntake> findByActiveTrueAndOpensOnLessThanEqualAndClosesOnGreaterThanEqualOrderByOpensOnAsc(LocalDate opensOn, LocalDate closesOn);
    List<AdmissionIntake> findAllByOrderByOpensOnDesc();
}
