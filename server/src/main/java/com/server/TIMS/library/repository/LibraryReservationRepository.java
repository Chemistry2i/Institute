package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryReservation;
import com.server.TIMS.library.domain.LibraryReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LibraryReservationRepository extends JpaRepository<LibraryReservation, UUID> {
    List<LibraryReservation> findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
        UUID institutionId, UUID catalogueItemId, LibraryReservationStatus status);
    boolean existsByInstitutionIdAndCatalogueItemIdAndStudentIdAndStatusIn(
        UUID institutionId, UUID catalogueItemId, UUID studentId, java.util.Collection<LibraryReservationStatus> statuses);
    Optional<LibraryReservation> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Page<LibraryReservation> findAllByInstitutionIdOrderByRequestedAtDesc(UUID institutionId, Pageable pageable);
    Page<LibraryReservation> findAllByInstitutionIdAndStatusOrderByRequestedAtDesc(
        UUID institutionId, LibraryReservationStatus status, Pageable pageable);
    List<LibraryReservation> findAllByInstitutionIdAndStatus(UUID institutionId, LibraryReservationStatus status);
    List<LibraryReservation> findAllByInstitutionIdAndStatusAndExpiresAtLessThanEqual(
        UUID institutionId, LibraryReservationStatus status, Instant now);
    List<LibraryReservation> findAllByInstitutionIdAndStatusAndReadyNotificationSentAtIsNull(
        UUID institutionId, LibraryReservationStatus status);
    List<LibraryReservation> findAllByInstitutionIdAndStatusAndPickupReminderSentAtIsNull(
        UUID institutionId, LibraryReservationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select hold from LibraryReservation hold where hold.id = :id and hold.institutionId = :institutionId")
    Optional<LibraryReservation> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
