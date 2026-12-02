package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudentStatusHistoryRepository extends JpaRepository<StudentStatusHistory, UUID> {
    List<StudentStatusHistory> findAllByInstitutionIdAndStudentIdOrderByChangedAtDesc(UUID institutionId, UUID studentId);
}
