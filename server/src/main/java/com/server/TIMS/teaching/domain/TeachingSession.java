package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name="teaching_sessions")
public class TeachingSession extends InstitutionScopedEntity {
    @Column(name="offering_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID offeringId;
    @Column(name="room_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID roomId;
    @Column(name="lecturer_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID lecturerId;
    @Column(name="session_date",nullable=false) private LocalDate sessionDate;
    @Column(name="starts_at",nullable=false) private LocalTime startsAt;
    @Column(name="ends_at",nullable=false) private LocalTime endsAt;
    @Enumerated(EnumType.STRING) @Column(name="session_type",nullable=false,length=20) private TeachingSessionType sessionType;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private TeachingSessionStatus status=TeachingSessionStatus.SCHEDULED;
    protected TeachingSession(){}
    public TeachingSession(UUID offeringId,UUID roomId,UUID lecturerId,LocalDate date,LocalTime starts,LocalTime ends,TeachingSessionType type){this.offeringId=offeringId;this.roomId=roomId;this.lecturerId=lecturerId;this.sessionDate=date;this.startsAt=starts;this.endsAt=ends;this.sessionType=type;}
    public UUID getOfferingId(){return offeringId;} public UUID getRoomId(){return roomId;} public UUID getLecturerId(){return lecturerId;}
    public LocalDate getSessionDate(){return sessionDate;} public LocalTime getStartsAt(){return startsAt;} public LocalTime getEndsAt(){return endsAt;}
    public TeachingSessionType getSessionType(){return sessionType;} public TeachingSessionStatus getStatus(){return status;}
}
