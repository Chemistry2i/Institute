package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.LedgerEntry;
import com.server.TIMS.finance.domain.LedgerEntryType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(UUID institutionId, UUID studentId);
    List<LedgerEntry> findAllByInstitutionIdAndStudentIdIn(UUID institutionId, Collection<UUID> studentIds);
    boolean existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(
        UUID institutionId, String sourceType, UUID sourceId, LedgerEntryType entryType);
}
