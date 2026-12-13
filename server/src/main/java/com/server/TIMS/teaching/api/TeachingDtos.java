package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.UUID;

public final class TeachingDtos {
    public record RoomRequest(@NotBlank @Size(max=24) String code,@NotBlank @Size(max=150) String name,
                              @Size(max=200) String location,@Positive int capacity,boolean active){}
    public record BulkRoomRequest(@Size(max=20) String wingPrefix,
                                  @Size(max=4) String separator,
                                  @Min(0) @Max(100000) int startNumber,
                                  @Min(0) @Max(100000) int endNumber,
                                  @Min(0) @Max(6) int zeroPad,
                                  @Size(max=80) String namePrefix,
                                  @Size(max=200) String location,
                                  @Positive int capacity,
                                  boolean active){}
    public record BulkRoomResponse(int requestedCount,int createdCount,int skippedCount,
                                   java.util.List<String> sampleCodes){}
    public record RoomResponse(UUID id,String code,String name,String location,int capacity,boolean active){}
    public record OfferingRequest(@NotNull UUID courseUnitId,@NotNull UUID academicPeriodId,@NotNull UUID programmeId,
                                  @Size(max=100) String cohort,@Positive int capacity,UUID assignedStaffId,UUID campusId){
        public OfferingRequest(UUID courseUnitId,UUID academicPeriodId,UUID programmeId,String cohort,int capacity,UUID assignedStaffId){
            this(courseUnitId,academicPeriodId,programmeId,cohort,capacity,assignedStaffId,null);
        }
    }
    public record OfferingResponse(UUID id,UUID courseUnitId,UUID academicPeriodId,UUID programmeId,String cohort,int capacity,UUID assignedStaffId,boolean active,UUID campusId){
        public OfferingResponse(UUID id,UUID courseUnitId,UUID academicPeriodId,UUID programmeId,String cohort,int capacity,UUID assignedStaffId,boolean active){
            this(id,courseUnitId,academicPeriodId,programmeId,cohort,capacity,assignedStaffId,active,null);
        }
    }
    public record SessionRequest(@NotNull UUID offeringId,@NotNull UUID roomId,UUID lecturerId,@NotNull LocalDate sessionDate,
                                 @NotNull LocalTime startsAt,@NotNull LocalTime endsAt,@NotNull TeachingSessionType sessionType){}
    public record SessionResponse(UUID id,UUID offeringId,UUID roomId,UUID lecturerId,LocalDate sessionDate,
                                  LocalTime startsAt,LocalTime endsAt,TeachingSessionType sessionType,TeachingSessionStatus status){}
    public record LecturerWorkloadResponse(UUID lecturerId, double scheduledContactHours,
                                           Double contractualHours, String allocationStatus) {}
    public record ContractualWorkloadRequest(@NotNull UUID academicPeriodId, @NotNull UUID lecturerId,
        @NotNull @DecimalMin("0.01") @Digits(integer=6,fraction=2) java.math.BigDecimal contractualHours) {}
    public record RoomUtilizationResponse(UUID roomId, String roomCode, int capacity,
                                          long scheduledSessions, long scheduledSeats,
                                          long registeredStudentSeats, double seatUtilizationPercent) {}
    public record AttendanceRequest(@NotNull UUID studentId,@NotNull AttendanceStatus status){}
    public record AttendanceResponse(UUID id,UUID teachingSessionId,UUID studentId,AttendanceStatus status){}
    public record CorrectionRequest(@NotNull UUID attendanceRecordId,@NotNull AttendanceStatus requestedStatus,
                                    @NotBlank @Size(max=500) String reason){}
    public record CorrectionResponse(UUID id,UUID attendanceRecordId,AttendanceStatus requestedStatus,String reason,
                                     CorrectionStatus status,UUID reviewedBy,java.time.LocalDateTime reviewedAt,String reviewNote){}
    public record CorrectionDecision(@NotBlank @Size(max=500) String note,@NotNull Boolean approved){}
}
