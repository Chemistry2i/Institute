package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.NotificationSchedule;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationScheduleRepository extends JpaRepository<NotificationSchedule, UUID> {
    List<NotificationSchedule> findAllByInstitutionIdOrderByNextRunAtAsc(UUID institutionId);
    Optional<NotificationSchedule> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select schedule from NotificationSchedule schedule
        where schedule.active = true and schedule.nextRunAt <= :now
        order by schedule.nextRunAt asc
        """)
    List<NotificationSchedule> lockDueSchedules(@Param("now") Instant now,
        org.springframework.data.domain.Pageable pageable);
}
