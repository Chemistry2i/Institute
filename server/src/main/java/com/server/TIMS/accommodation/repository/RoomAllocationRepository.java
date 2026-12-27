package com.server.TIMS.accommodation.repository;

import com.server.TIMS.accommodation.domain.RoomAllocation;
import com.server.TIMS.accommodation.domain.RoomAllocationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoomAllocationRepository extends JpaRepository<RoomAllocation, UUID> {
    List<RoomAllocation> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<RoomAllocation> findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
        UUID institutionId, UUID studentId);
    List<RoomAllocation> findAllByInstitutionIdAndRoomIdAndStatusIn(
        UUID institutionId, UUID roomId, List<RoomAllocationStatus> statuses);
    List<RoomAllocation> findAllByInstitutionIdAndStatusIn(
        UUID institutionId, List<RoomAllocationStatus> statuses);
    Optional<RoomAllocation> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
    boolean existsByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatusIn(
        UUID institutionId, UUID studentId, UUID academicPeriodId, List<RoomAllocationStatus> statuses);
    boolean existsByInstitutionIdAndInvoiceId(UUID institutionId, UUID invoiceId);
    long countByInstitutionIdAndStatusIn(UUID institutionId, List<RoomAllocationStatus> statuses);
    Optional<RoomAllocation> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select allocation from RoomAllocation allocation where allocation.id = :id and allocation.institutionId = :institutionId")
    Optional<RoomAllocation> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
