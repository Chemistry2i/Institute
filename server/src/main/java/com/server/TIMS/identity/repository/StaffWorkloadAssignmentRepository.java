package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffWorkloadAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffWorkloadAssignmentRepository extends JpaRepository<StaffWorkloadAssignment, UUID> {
    interface MonthlyWorkload {
        Integer getTrendYear();
        Integer getTrendMonth();
        Long getAssignments();
        BigDecimal getWorkloadHours();
    }

    @Query("""
        select function('year', assignment.startsOn) as trendYear,
               function('month', assignment.startsOn) as trendMonth,
               count(assignment.id) as assignments,
               sum(assignment.workloadHours) as workloadHours
        from StaffWorkloadAssignment assignment
        where assignment.institutionId = :institutionId
          and assignment.startsOn >= :from and assignment.startsOn < :to
        group by function('year', assignment.startsOn), function('month', assignment.startsOn)
        """)
    List<MonthlyWorkload> monthlyWorkload(@Param("institutionId") UUID institutionId,
        @Param("from") LocalDate from, @Param("to") LocalDate to);

    List<StaffWorkloadAssignment> findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(
        UUID institutionId, UUID accountId);
    Optional<StaffWorkloadAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
