package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentComplaint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentComplaintRepository extends JpaRepository<StudentComplaint, UUID> {
    List<StudentComplaint> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentComplaint> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentComplaint> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
