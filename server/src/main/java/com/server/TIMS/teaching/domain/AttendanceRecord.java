package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name="attendance_records")
public class AttendanceRecord extends InstitutionScopedEntity {
    @Column(name="teaching_session_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID teachingSessionId;
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AttendanceStatus status;
    @Column(name="recorded_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID recordedBy;
    @Column(name="recorded_at",nullable=false) private LocalDateTime recordedAt=LocalDateTime.now();
    protected AttendanceRecord(){}
    public AttendanceRecord(UUID sessionId,UUID studentId,AttendanceStatus status,UUID recordedBy){this.teachingSessionId=sessionId;this.studentId=studentId;this.status=status;this.recordedBy=recordedBy;}
    public UUID getTeachingSessionId(){return teachingSessionId;} public UUID getStudentId(){return studentId;} public AttendanceStatus getStatus(){return status;}
    public void setStatus(AttendanceStatus status){this.status=status;this.recordedAt=LocalDateTime.now();}
    public void setStatus(AttendanceStatus status,UUID recordedBy){this.status=status;this.recordedBy=recordedBy;this.recordedAt=LocalDateTime.now();}
}
