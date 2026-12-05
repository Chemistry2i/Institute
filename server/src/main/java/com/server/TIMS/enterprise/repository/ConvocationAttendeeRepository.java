package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.ConvocationAttendee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConvocationAttendeeRepository extends JpaRepository<ConvocationAttendee, UUID> {
    List<ConvocationAttendee> findAllByInstitutionIdAndEventIdOrderByAwardClassificationAscSeatNumberAsc(
        UUID institutionId, UUID eventId);
    Optional<ConvocationAttendee> findByInstitutionIdAndEventIdAndCandidateId(
        UUID institutionId, UUID eventId, UUID candidateId);
    Optional<ConvocationAttendee> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attendee from ConvocationAttendee attendee where attendee.id = :id and attendee.institutionId = :institutionId")
    Optional<ConvocationAttendee> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attendee from ConvocationAttendee attendee where attendee.institutionId = :institutionId and attendee.eventId = :eventId and attendee.ticketCode = :ticketCode")
    Optional<ConvocationAttendee> findByInstitutionIdAndEventIdAndTicketCode(
        @Param("institutionId") UUID institutionId, @Param("eventId") UUID eventId,
        @Param("ticketCode") String ticketCode);
    boolean existsByInstitutionIdAndEventIdAndSeatNumber(UUID institutionId, UUID eventId, String seatNumber);
}
