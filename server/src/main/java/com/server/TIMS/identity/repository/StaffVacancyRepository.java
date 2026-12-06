package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffVacancy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffVacancyRepository extends JpaRepository<StaffVacancy, UUID> {
    Optional<StaffVacancy> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StaffVacancy> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
}
