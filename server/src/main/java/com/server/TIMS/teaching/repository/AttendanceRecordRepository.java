package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.AttendanceRecord;
import com.server.TIMS.teaching.domain.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID> {
    Optional<AttendanceRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<AttendanceRecord> findByInstitutionIdAndTeachingSessionIdAndStudentId(
        UUID institutionId, UUID sessionId, UUID studentId);
    List<AttendanceRecord> findAllByInstitutionIdAndTeachingSessionId(UUID institutionId, UUID sessionId);
    List<AttendanceRecord> findAllByInstitutionIdAndStudentIdInOrderByRecordedAtDesc(
        UUID institutionId, List<UUID> studentIds);
    long countByInstitutionIdAndStudentIdAndStatus(UUID institutionId, UUID studentId, AttendanceStatus status);
}
