package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationAttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationAttendanceRecordRepository extends JpaRepository<ExaminationAttendanceRecord, UUID> {
    List<ExaminationAttendanceRecord> findAllByInstitutionIdAndExaminationScheduleId(
            UUID institutionId, UUID examinationScheduleId);
    List<ExaminationAttendanceRecord> findAllByInstitutionIdAndExaminationPermitId(
            UUID institutionId, UUID examinationPermitId);
    List<ExaminationAttendanceRecord> findAllByInstitutionIdAndStudentId(
            UUID institutionId, UUID studentId);
    List<ExaminationAttendanceRecord> findAllByInstitutionIdAndAttendanceStatus(
            UUID institutionId, String attendanceStatus);
    Optional<ExaminationAttendanceRecord> findByInstitutionIdAndExaminationScheduleIdAndStudentId(
            UUID institutionId, UUID examinationScheduleId, UUID studentId);
}