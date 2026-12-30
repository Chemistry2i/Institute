package com.server.TIMS.teaching.repository;

import com.server.TIMS.teaching.domain.AttendanceRecord;
import com.server.TIMS.teaching.domain.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID> {
    interface MonthlyAttendance {
        Integer getTrendYear();
        Integer getTrendMonth();
        Long getAttendanceRecords();
        Long getPresentRecords();
        Long getCountedRecords();
    }

    @Query("""
        select function('year', session.sessionDate) as trendYear,
               function('month', session.sessionDate) as trendMonth,
               count(record.id) as attendanceRecords,
               sum(case when record.status = com.server.TIMS.teaching.domain.AttendanceStatus.PRESENT
                   then 1 else 0 end) as presentRecords,
               sum(case when record.status <> com.server.TIMS.teaching.domain.AttendanceStatus.EXCUSED
                   then 1 else 0 end) as countedRecords
        from AttendanceRecord record, TeachingSession session
        where record.institutionId = :institutionId and session.institutionId = :institutionId
          and record.teachingSessionId = session.id
          and session.sessionDate >= :from and session.sessionDate < :to
        group by function('year', session.sessionDate), function('month', session.sessionDate)
        """)
    List<MonthlyAttendance> monthlyAttendance(@Param("institutionId") UUID institutionId,
        @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);

    Optional<AttendanceRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AttendanceRecord> findAllByInstitutionId(UUID institutionId);
    Optional<AttendanceRecord> findByInstitutionIdAndTeachingSessionIdAndStudentId(
        UUID institutionId, UUID sessionId, UUID studentId);
    List<AttendanceRecord> findAllByInstitutionIdAndTeachingSessionId(UUID institutionId, UUID sessionId);
    List<AttendanceRecord> findAllByInstitutionIdAndStudentIdInOrderByRecordedAtDesc(
        UUID institutionId, List<UUID> studentIds);
    long countByInstitutionIdAndStudentIdAndStatus(UUID institutionId, UUID studentId, AttendanceStatus status);
}
