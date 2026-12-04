package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "examination_attendance_records")
public class ExaminationAttendanceRecord extends InstitutionScopedEntity {
    @Column(name = "examination_schedule_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationScheduleId;

    @Column(name = "examination_permit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPermitId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "attendance_status", nullable = false, length = 30)
    private String attendanceStatus;

    @Column(name = "check_in_time")
    private Instant checkInTime;

    @Column(name = "check_out_time")
    private Instant checkOutTime;

    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;

    @Column(name = "notes", length = 500)
    private String notes;

    protected ExaminationAttendanceRecord() {}

    public ExaminationAttendanceRecord(UUID examinationScheduleId, UUID examinationPermitId,
                                       UUID studentId, String attendanceStatus,
                                       UUID verifiedBy, String notes) {
        this.examinationScheduleId = examinationScheduleId;
        this.examinationPermitId = examinationPermitId;
        this.studentId = studentId;
        this.attendanceStatus = attendanceStatus;
        this.verifiedBy = verifiedBy;
        this.notes = notes;
    }

    public UUID getExaminationScheduleId() { return examinationScheduleId; }
    public UUID getExaminationPermitId() { return examinationPermitId; }
    public UUID getStudentId() { return studentId; }
    public String getAttendanceStatus() { return attendanceStatus; }
    public Instant getCheckInTime() { return checkInTime; }
    public Instant getCheckOutTime() { return checkOutTime; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public String getNotes() { return notes; }

    public void checkIn() {
        this.checkInTime = Instant.now();
        this.attendanceStatus = "PRESENT";
    }

    public void checkOut() {
        this.checkOutTime = Instant.now();
    }
}