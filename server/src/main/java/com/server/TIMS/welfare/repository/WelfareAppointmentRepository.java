package com.server.TIMS.welfare.repository;

import com.server.TIMS.welfare.domain.WelfareAppointment;
import com.server.TIMS.welfare.domain.WelfareAppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WelfareAppointmentRepository extends JpaRepository<WelfareAppointment, UUID> {
    List<WelfareAppointment> findAllByInstitutionIdOrderByStartsAtDesc(UUID institutionId);
    List<WelfareAppointment> findAllByInstitutionIdAndCaseIdInOrderByStartsAtDesc(
        UUID institutionId, List<UUID> caseIds);
    long countByInstitutionIdAndStatusAndStartsAtAfter(
        UUID institutionId, WelfareAppointmentStatus status, Instant startsAt);
    Optional<WelfareAppointment> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select appointment from WelfareAppointment appointment where appointment.id = :id and appointment.institutionId = :institutionId")
    Optional<WelfareAppointment> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
