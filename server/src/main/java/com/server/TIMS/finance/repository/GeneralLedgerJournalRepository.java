package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.GeneralLedgerJournal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GeneralLedgerJournalRepository extends JpaRepository<GeneralLedgerJournal, UUID> {
    boolean existsByInstitutionIdAndSourceTypeAndSourceId(UUID institutionId, String sourceType, UUID sourceId);
    List<GeneralLedgerJournal> findAllByInstitutionIdOrderByPostedAtAsc(UUID institutionId);
}
