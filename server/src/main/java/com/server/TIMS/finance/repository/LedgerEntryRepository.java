package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.LedgerEntry; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry,UUID>{List<LedgerEntry> findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(UUID institutionId,UUID studentId); boolean existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(UUID institutionId,String sourceType,UUID sourceId,com.server.TIMS.finance.domain.LedgerEntryType entryType);}
