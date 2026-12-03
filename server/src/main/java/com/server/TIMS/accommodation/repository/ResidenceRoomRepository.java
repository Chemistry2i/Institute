package com.server.TIMS.accommodation.repository;

import com.server.TIMS.accommodation.domain.ResidenceRoom;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResidenceRoomRepository extends JpaRepository<ResidenceRoom, UUID> {
    List<ResidenceRoom> findAllByInstitutionIdOrderByRoomNumberAsc(UUID institutionId);
    List<ResidenceRoom> findAllByInstitutionIdAndResidenceIdInOrderByRoomNumberAsc(
        UUID institutionId, Collection<UUID> residenceIds);
    List<ResidenceRoom> findAllByInstitutionIdAndActiveTrueOrderByRoomNumberAsc(UUID institutionId);
    Optional<ResidenceRoom> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ResidenceRoom> findByIdAndInstitutionIdAndResidenceId(UUID id, UUID institutionId, UUID residenceId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select room from ResidenceRoom room where room.id = :id and room.institutionId = :institutionId")
    Optional<ResidenceRoom> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    boolean existsByInstitutionIdAndResidenceIdAndRoomNumberIgnoreCase(
        UUID institutionId, UUID residenceId, String roomNumber);
}
