package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.GeneralLedgerLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GeneralLedgerLineRepository extends JpaRepository<GeneralLedgerLine, UUID> {
    List<GeneralLedgerLine> findAllByInstitutionId(UUID institutionId);
}
