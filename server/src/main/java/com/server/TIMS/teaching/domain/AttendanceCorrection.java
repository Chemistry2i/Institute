package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name="attendance_corrections")
public class AttendanceCorrection extends InstitutionScopedEntity {
    @Column(name="attendance_record_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID attendanceRecordId;
    @Enumerated(EnumType.STRING) @Column(name="requested_status",nullable=false,length=20) private AttendanceStatus requestedStatus;
    @Column(nullable=false,length=500) private String reason;
    @Column(name="requested_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID requestedBy;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private CorrectionStatus status=CorrectionStatus.PENDING;
    @Column(name="reviewed_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID reviewedBy;
    @Column(name="reviewed_at") private LocalDateTime reviewedAt;
    @Column(name="review_note",length=500) private String reviewNote;
    protected AttendanceCorrection(){}
    public AttendanceCorrection(UUID attendanceRecordId,AttendanceStatus requestedStatus,String reason,UUID requestedBy){
        this.attendanceRecordId=attendanceRecordId;this.requestedStatus=requestedStatus;this.reason=reason;this.requestedBy=requestedBy;
    }
    public UUID getAttendanceRecordId(){return attendanceRecordId;} public AttendanceStatus getRequestedStatus(){return requestedStatus;}
    public String getReason(){return reason;} public CorrectionStatus getStatus(){return status;}
    public UUID getReviewedBy(){return reviewedBy;} public LocalDateTime getReviewedAt(){return reviewedAt;} public String getReviewNote(){return reviewNote;}
    public void approve(UUID reviewer,String note){decide(reviewer,note,CorrectionStatus.APPROVED);}
    public void reject(UUID reviewer,String note){decide(reviewer,note,CorrectionStatus.REJECTED);}
    private void decide(UUID reviewer,String note,CorrectionStatus outcome){
        if(status!=CorrectionStatus.PENDING)throw new IllegalArgumentException("Correction is not pending");
        status=outcome;reviewedBy=reviewer;reviewedAt=LocalDateTime.now();reviewNote=note;
    }
}
