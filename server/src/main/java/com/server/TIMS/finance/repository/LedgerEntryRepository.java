package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.LedgerEntry;
import com.server.TIMS.finance.domain.LedgerEntryType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    interface CurrencyBalance {
        String getCurrency();
        java.math.BigDecimal getBalance();
    }

    List<LedgerEntry> findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(UUID institutionId, UUID studentId);
    List<LedgerEntry> findAllByInstitutionIdAndStudentIdIn(UUID institutionId, Collection<UUID> studentIds);
    @Query(value = """
        select currency as currency,
               coalesce(sum(case when entry_type = 'DEBIT' then amount else -amount end), 0) as balance
        from ledger_entries
        where institution_id = :institutionId
        group by currency
        """, nativeQuery = true)
    List<CurrencyBalance> dashboardBalances(@Param("institutionId") UUID institutionId);
    boolean existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(
        UUID institutionId, String sourceType, UUID sourceId, LedgerEntryType entryType);
}
