package com.server.TIMS.finance.application;

import com.server.TIMS.enterprise.domain.GlAccount;
import com.server.TIMS.enterprise.repository.GlAccountRepository;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.domain.GeneralLedgerJournal;
import com.server.TIMS.finance.domain.GeneralLedgerLine;
import com.server.TIMS.finance.domain.LedgerEntryType;
import com.server.TIMS.finance.repository.GeneralLedgerJournalRepository;
import com.server.TIMS.finance.repository.GeneralLedgerLineRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class GeneralLedgerService {
    private final GlAccountRepository accounts;
    private final GeneralLedgerJournalRepository journals;
    private final GeneralLedgerLineRepository lines;

    public GeneralLedgerService(GlAccountRepository accounts, GeneralLedgerJournalRepository journals,
                                GeneralLedgerLineRepository lines) {
        this.accounts = accounts;
        this.journals = journals;
        this.lines = lines;
    }

    @Transactional
    public void post(UUID institutionId, String currency, BigDecimal amount, LedgerEntryType entryType,
                     String sourceType, UUID sourceId, String description) {
        if (journals.existsByInstitutionIdAndSourceTypeAndSourceId(institutionId, sourceType, sourceId)) {
            throw new IllegalArgumentException("General ledger source has already been posted");
        }
        if (currency == null || !currency.trim().matches("[A-Za-z]{3}") || amount == null
            || sourceType == null || sourceId == null || description == null) {
            throw new IllegalArgumentException("A valid currency and complete source are required for ledger posting");
        }
        String normalizedCurrency = currency.trim().toUpperCase(Locale.ROOT);
        BigDecimal value = amount.setScale(4, RoundingMode.HALF_UP);
        if (value.signum() <= 0) throw new IllegalArgumentException("Ledger amount must be positive");

        GlAccount receivables = account(institutionId, "1000-AR-" + normalizedCurrency,
            "Student receivables " + normalizedCurrency, "ASSET", normalizedCurrency);
        GlAccount cash = account(institutionId, "1010-CASH-" + normalizedCurrency,
            "Cash and bank " + normalizedCurrency, "ASSET", normalizedCurrency);
        GlAccount tuition = account(institutionId, "4000-TUITION-" + normalizedCurrency,
            "Tuition and fee revenue " + normalizedCurrency, "REVENUE", normalizedCurrency);
        GlAccount fineRevenue = account(institutionId, "4010-FINES-" + normalizedCurrency,
            "Fines and charges revenue " + normalizedCurrency, "REVENUE", normalizedCurrency);
        GlAccount otherRevenue = account(institutionId, "4020-OTHER-" + normalizedCurrency,
            "Other finance revenue " + normalizedCurrency, "REVENUE", normalizedCurrency);
        GlAccount waiverExpense = account(institutionId, "5010-WAIVERS-" + normalizedCurrency,
            "Scholarships and waivers " + normalizedCurrency, "EXPENSE", normalizedCurrency);
        GlAccount refundExpense = account(institutionId, "5020-REFUNDS-" + normalizedCurrency,
            "Refund expense " + normalizedCurrency, "EXPENSE", normalizedCurrency);

        GlAccount debitAccount;
        GlAccount creditAccount;
        if (entryType == LedgerEntryType.CREDIT && "ADJUSTMENT".equals(sourceType)) {
            debitAccount = waiverExpense;
            creditAccount = receivables;
        } else if (entryType == LedgerEntryType.CREDIT) {
            debitAccount = cash;
            creditAccount = receivables;
        } else if ("PAYMENT_REVERSAL".equals(sourceType)) {
            debitAccount = receivables;
            creditAccount = cash;
        } else if ("REFUND".equals(sourceType)) {
            debitAccount = refundExpense;
            creditAccount = cash;
        } else {
            debitAccount = receivables;
            creditAccount = "LIBRARY_FINE".equals(sourceType) ? fineRevenue
                : "INVOICE".equals(sourceType) ? tuition : otherRevenue;
        }

        GeneralLedgerJournal journal = new GeneralLedgerJournal(sourceType, sourceId, normalizedCurrency, description);
        journal.assignInstitutionId(institutionId);
        journals.save(journal);
        GeneralLedgerLine debit = new GeneralLedgerLine(journal.getId(), debitAccount.getId(), value, BigDecimal.ZERO);
        debit.assignInstitutionId(institutionId);
        lines.save(debit);
        GeneralLedgerLine credit = new GeneralLedgerLine(journal.getId(), creditAccount.getId(), BigDecimal.ZERO, value);
        credit.assignInstitutionId(institutionId);
        lines.save(credit);
    }

    @Transactional
    public void postRealizedFx(UUID institutionId, UUID settlementId, BigDecimal gainLossUgx, String description) {
        BigDecimal value = gainLossUgx.abs().setScale(4, RoundingMode.HALF_UP);
        if (value.signum() == 0) return;
        if (journals.existsByInstitutionIdAndSourceTypeAndSourceId(institutionId, "FX_SETTLEMENT", settlementId)) {
            throw new IllegalArgumentException("FX settlement has already been posted to the general ledger");
        }
        GlAccount clearing = account(institutionId, "1090-FX-CLEARING-UGX",
            "Realized FX clearing UGX", "ASSET", "UGX");
        GlAccount gain = account(institutionId, "4030-FX-GAIN-UGX",
            "Realized foreign exchange gain UGX", "REVENUE", "UGX");
        GlAccount loss = account(institutionId, "5030-FX-LOSS-UGX",
            "Realized foreign exchange loss UGX", "EXPENSE", "UGX");
        GeneralLedgerJournal journal = new GeneralLedgerJournal("FX_SETTLEMENT", settlementId, "UGX", description);
        journal.assignInstitutionId(institutionId);
        journals.save(journal);
        GeneralLedgerLine debit = gainLossUgx.signum() > 0
            ? new GeneralLedgerLine(journal.getId(), clearing.getId(), value, BigDecimal.ZERO)
            : new GeneralLedgerLine(journal.getId(), loss.getId(), value, BigDecimal.ZERO);
        debit.assignInstitutionId(institutionId);
        lines.save(debit);
        GeneralLedgerLine credit = gainLossUgx.signum() > 0
            ? new GeneralLedgerLine(journal.getId(), gain.getId(), BigDecimal.ZERO, value)
            : new GeneralLedgerLine(journal.getId(), clearing.getId(), BigDecimal.ZERO, value);
        credit.assignInstitutionId(institutionId);
        lines.save(credit);
    }

    @Transactional(readOnly = true)
    public FinanceDtos.GeneralLedgerReport report(String type, LocalDate from, LocalDate to) {
        UUID tenant = TenantContext.requireInstitutionId();
        List<GeneralLedgerJournal> tenantJournals = journals.findAllByInstitutionIdOrderByPostedAtAsc(tenant);
        Map<UUID, GeneralLedgerJournal> journalById = new HashMap<>();
        tenantJournals.forEach(row -> journalById.put(row.getId(), row));
        Instant fromInstant = from == null ? null : from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant toExclusive = to == null ? null : to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Map<UUID, GlAccount> accountById = new HashMap<>();
        accounts.findByInstitutionIdOrderByAccountCodeAsc(tenant).forEach(row -> accountById.put(row.getId(), row));
        Map<UUID, BigDecimal[]> sums = new LinkedHashMap<>();
        for (GeneralLedgerLine line : lines.findAllByInstitutionId(tenant)) {
            GeneralLedgerJournal journal = journalById.get(line.getJournalId());
            GlAccount account = accountById.get(line.getAccountId());
            if (journal == null || account == null) continue;
            if (fromInstant != null && journal.getPostedAt().isBefore(fromInstant)) continue;
            if (toExclusive != null && !journal.getPostedAt().isBefore(toExclusive)) continue;
            if ("INCOME_STATEMENT".equals(type) && !isIncomeAccount(account.getAccountType())) continue;
            if ("BALANCE_SHEET".equals(type) && isIncomeAccount(account.getAccountType())) continue;
            BigDecimal[] total = sums.computeIfAbsent(account.getId(), ignored ->
                new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            total[0] = total[0].add(line.getDebit());
            total[1] = total[1].add(line.getCredit());
        }
        List<FinanceDtos.GeneralLedgerReportLine> reportLines = new ArrayList<>();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal[]> entry : sums.entrySet()) {
            GlAccount account = accountById.get(entry.getKey());
            BigDecimal debit = entry.getValue()[0];
            BigDecimal credit = entry.getValue()[1];
            totalDebit = totalDebit.add(debit);
            totalCredit = totalCredit.add(credit);
            boolean debitNormal = isDebitNormal(account.getAccountType());
            BigDecimal balance = debitNormal ? debit.subtract(credit) : credit.subtract(debit);
            reportLines.add(new FinanceDtos.GeneralLedgerReportLine(account.getId(), account.getAccountCode(),
                account.getAccountName(), account.getAccountType(), account.getCurrency(), debit, credit, balance));
        }
        reportLines.sort(Comparator.comparing(FinanceDtos.GeneralLedgerReportLine::accountCode));
        return new FinanceDtos.GeneralLedgerReport(type, from, to, reportLines,
            totalDebit, totalCredit, totalDebit.subtract(totalCredit).abs().compareTo(new BigDecimal("0.0001")) < 0);
    }

    private GlAccount account(UUID institutionId, String code, String name, String type, String currency) {
        return accounts.findByInstitutionIdAndAccountCodeIgnoreCase(institutionId, code).orElseGet(() -> {
            GlAccount created = new GlAccount(code, name, type, currency, BigDecimal.ZERO);
            created.assignInstitutionId(institutionId);
            return accounts.save(created);
        });
    }

    private boolean isIncomeAccount(String type) {
        String normalized = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("REVENUE") || normalized.equals("INCOME") || normalized.equals("EXPENSE");
    }

    private boolean isDebitNormal(String type) {
        String normalized = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("ASSET") || normalized.equals("EXPENSE");
    }
}
