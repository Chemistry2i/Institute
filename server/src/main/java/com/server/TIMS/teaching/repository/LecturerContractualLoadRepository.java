package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.LecturerContractualLoad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LecturerContractualLoadRepository extends JpaRepository<LecturerContractualLoad, UUID> {
    List<LecturerContractualLoad> findAllByInstitutionIdAndAcademicPeriodId(
        UUID institutionId, UUID academicPeriodId);

    Optional<LecturerContractualLoad> findByInstitutionIdAndAcademicPeriodIdAndLecturerId(
        UUID institutionId, UUID academicPeriodId, UUID lecturerId);
}
