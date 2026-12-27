package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentNumberSequence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StudentNumberSequenceRepository extends JpaRepository<StudentNumberSequence, UUID> {
    Optional<StudentNumberSequence> findByInstitutionIdAndProgrammeIdAndAdmissionYear(
        UUID institutionId, UUID programmeId, int admissionYear);
}
