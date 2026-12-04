package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentDisciplinaryCase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentDisciplinaryCaseRepository extends JpaRepository<StudentDisciplinaryCase, UUID> {
    List<StudentDisciplinaryCase> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentDisciplinaryCase> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentDisciplinaryCase> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
