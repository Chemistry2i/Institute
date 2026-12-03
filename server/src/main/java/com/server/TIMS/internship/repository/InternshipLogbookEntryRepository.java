package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.InternshipLogbookEntry;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InternshipLogbookEntryRepository extends JpaRepository<InternshipLogbookEntry, UUID> {
    List<InternshipLogbookEntry> findAllByInstitutionIdAndPlacementIdOrderByWorkDateDesc(
        UUID institutionId, UUID placementId);
    List<InternshipLogbookEntry> findAllByInstitutionIdOrderBySubmittedAtDesc(UUID institutionId);
    Optional<InternshipLogbookEntry> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select entry from InternshipLogbookEntry entry where entry.id = :id and entry.institutionId = :institutionId")
    Optional<InternshipLogbookEntry> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
