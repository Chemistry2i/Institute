package com.server.TIMS.reports.repository;

import com.server.TIMS.reports.domain.ReportSchedule;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReportScheduleRepository extends JpaRepository<ReportSchedule, UUID> {
    List<ReportSchedule> findAllByInstitutionIdOrderByNextRunAtAsc(UUID institutionId);
    Optional<ReportSchedule> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select schedule from ReportSchedule schedule
        where schedule.active = true and schedule.nextRunAt <= :now
        order by schedule.nextRunAt asc
        """)
    List<ReportSchedule> lockDueSchedules(@Param("now") Instant now, Pageable pageable);
}
