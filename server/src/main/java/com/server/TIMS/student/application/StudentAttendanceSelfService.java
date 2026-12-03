package com.server.TIMS.student.application;

import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.api.StudentAttendanceDtos;
import com.server.TIMS.teaching.domain.AttendanceStatus;
import com.server.TIMS.teaching.repository.AttendanceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentAttendanceSelfService {
    private final CurrentStudentProvider currentStudent;
    private final AttendanceRecordRepository attendance;

    public StudentAttendanceSelfService(CurrentStudentProvider currentStudent, AttendanceRecordRepository attendance) {
        this.currentStudent = currentStudent;
        this.attendance = attendance;
    }

    @Transactional(readOnly = true)
    public StudentAttendanceDtos.Summary summary() {
        var institutionId = TenantContext.requireInstitutionId();
        var studentId = currentStudent.currentStudent().getId();
        return new StudentAttendanceDtos.Summary(
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.PRESENT),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.ABSENT),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.EXCUSED),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.LATE));
    }
}
