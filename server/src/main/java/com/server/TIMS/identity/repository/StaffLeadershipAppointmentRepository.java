package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffLeadershipAppointmentRepository extends JpaRepository<StaffLeadershipAppointment, UUID> {
    List<StaffLeadershipAppointment> findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(
        UUID institutionId, UUID accountId);

    List<StaffLeadershipAppointment> findAllByInstitutionIdAndAcademicUnitIdInOrderByStartsOnDesc(
        UUID institutionId, java.util.Collection<UUID> academicUnitIds);

    Optional<StaffLeadershipAppointment> findByIdAndInstitutionIdAndAccountId(
        UUID id, UUID institutionId, UUID accountId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select appointment from StaffLeadershipAppointment appointment
        where appointment.id = :id and appointment.institutionId = :institutionId
            and appointment.accountId = :accountId
        """)
    Optional<StaffLeadershipAppointment> findByIdAndInstitutionIdAndAccountIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId,
        @Param("accountId") UUID accountId);
}
