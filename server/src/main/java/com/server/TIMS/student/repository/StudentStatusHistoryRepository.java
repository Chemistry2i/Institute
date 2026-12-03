package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.domain.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.time.LocalDateTime;
import java.util.UUID;

public interface StudentStatusHistoryRepository extends JpaRepository<StudentStatusHistory, UUID> {
    List<StudentStatusHistory> findAllByInstitutionIdAndStudentIdOrderByChangedAtDesc(UUID institutionId, UUID studentId);
    long countByInstitutionIdAndPreviousStatusIsNullAndChangedAtGreaterThanEqualAndChangedAtLessThan(
        UUID institutionId, LocalDateTime start, LocalDateTime end);
    long countByInstitutionIdAndNewStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
        UUID institutionId, StudentStatus status, LocalDateTime start, LocalDateTime end);
    long countByInstitutionIdAndPreviousStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
        UUID institutionId, StudentStatus status, LocalDateTime start, LocalDateTime end);
}
