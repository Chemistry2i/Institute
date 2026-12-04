package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryFineCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface LibraryFineChargeRepository extends JpaRepository<LibraryFineCharge, UUID> {
    interface CurrencyTotal {
        String getCurrency();
        BigDecimal getTotal();
    }

    Optional<LibraryFineCharge> findTopByInstitutionIdAndLoanIdAndDueOnOrderByAssessedOnDesc(
        UUID institutionId, UUID loanId, LocalDate dueOn);

    boolean existsByInstitutionIdAndLoanIdAndDueOnAndAssessedOn(
        UUID institutionId, UUID loanId, LocalDate dueOn, LocalDate assessedOn);

    @Query("""
        select coalesce(sum(charge.amount), 0) from LibraryFineCharge charge
        where charge.institutionId = :institutionId and charge.loanId = :loanId
          and charge.currency = :currency
        """)
    BigDecimal totalForLoanAndCurrency(@Param("institutionId") UUID institutionId,
                                       @Param("loanId") UUID loanId,
                                       @Param("currency") String currency);

    @Query("""
        select charge.currency as currency, sum(charge.amount) as total
        from LibraryFineCharge charge
        where charge.institutionId = :institutionId and charge.loanId = :loanId
        group by charge.currency
        """)
    java.util.List<CurrencyTotal> totalsByCurrencyForLoan(
        @Param("institutionId") UUID institutionId, @Param("loanId") UUID loanId);
}
