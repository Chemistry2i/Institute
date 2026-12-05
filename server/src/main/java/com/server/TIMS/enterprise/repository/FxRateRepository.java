package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.FxRate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FxRateRepository extends JpaRepository<FxRate, UUID> {
    List<FxRate> findByInstitutionIdOrderByEffectiveDateDesc(UUID institutionId);
    Optional<FxRate> findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDate(
        UUID institutionId, String baseCurrency, String quoteCurrency, java.time.LocalDate effectiveDate);
    Optional<FxRate> findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDateLessThanEqualAndActiveTrueOrderByEffectiveDateDesc(
        UUID institutionId, String baseCurrency, String quoteCurrency, java.time.LocalDate effectiveDate);
}
