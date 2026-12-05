package com.server.TIMS.enterprise.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.enterprise.domain.FxRate;
import com.server.TIMS.enterprise.repository.FxRateRepository;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FxRateFeedAutomationTest {
    private final FxRateRepository rates = mock(FxRateRepository.class);
    private final InstitutionRepository institutions = mock(InstitutionRepository.class);
    private final FxRateFeedAutomation automation = new FxRateFeedAutomation(
        "", "", new ObjectMapper(), institutions, rates);

    @Test
    void insertsValidatedRateForAnActiveInstitution() throws Exception {
        UUID institutionId = UUID.randomUUID();
        when(institutions.findById(institutionId)).thenReturn(Optional.of(
            new Institution("Test Institution", "TEST", "UTC", "UGX")));

        automation.importRates(new ObjectMapper().readTree("""
            {"rates":[{"institutionId":"%s","baseCurrency":"usd","quoteCurrency":"ugx",
              "rate":3700.5,"effectiveDate":"%s"}]}
            """.formatted(institutionId, LocalDate.now())));

        var saved = org.mockito.ArgumentCaptor.forClass(FxRate.class);
        verify(rates).save(saved.capture());
        assertThat(saved.getValue().getBaseCurrency()).isEqualTo("USD");
        assertThat(saved.getValue().getQuoteCurrency()).isEqualTo("UGX");
        assertThat(saved.getValue().getRate()).isEqualByComparingTo("3700.5");
        assertThat(saved.getValue().getInstitutionId()).isEqualTo(institutionId);
    }

    @Test
    void updatesAnExistingExactDateRateInsteadOfCreatingDuplicates() throws Exception {
        UUID institutionId = UUID.randomUUID();
        LocalDate effectiveDate = LocalDate.now();
        when(institutions.findById(institutionId)).thenReturn(Optional.of(
            new Institution("Test Institution", "TEST", "UTC", "UGX")));
        FxRate existing = new FxRate("USD", "UGX", new BigDecimal("3600"), effectiveDate);
        existing.assignInstitutionId(institutionId);
        when(rates.findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDate(
            institutionId, "USD", "UGX", effectiveDate)).thenReturn(Optional.of(existing));

        automation.importRates(new ObjectMapper().readTree("""
            {"rates":[{"institutionId":"%s","baseCurrency":"USD","quoteCurrency":"UGX",
              "rate":3700,"effectiveDate":"%s"}]}
            """.formatted(institutionId, effectiveDate)));

        assertThat(existing.getRate()).isEqualByComparingTo("3700");
        verify(rates).save(existing);
    }

    @Test
    void rejectsDuplicatePairAndDateBeforeWritingRates() throws Exception {
        UUID institutionId = UUID.randomUUID();
        when(institutions.findById(institutionId)).thenReturn(Optional.of(
            new Institution("Test Institution", "TEST", "UTC", "UGX")));
        String row = """
            {"institutionId":"%s","baseCurrency":"USD","quoteCurrency":"UGX",
             "rate":3700,"effectiveDate":"%s"}
            """.formatted(institutionId, LocalDate.now());

        assertThatThrownBy(() -> automation.importRates(
            new ObjectMapper().readTree("{\"rates\":[" + row + "," + row + "]}")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("FX feed contains a duplicate rate key");
        verifyNoInteractions(rates);
    }

    @Test
    void rejectsRatesThatCannotBeStoredWithoutRounding() throws Exception {
        UUID institutionId = UUID.randomUUID();
        when(institutions.findById(institutionId)).thenReturn(Optional.of(
            new Institution("Test Institution", "TEST", "UTC", "UGX")));

        assertThatThrownBy(() -> automation.importRates(new ObjectMapper().readTree("""
            {"rates":[{"institutionId":"%s","baseCurrency":"USD","quoteCurrency":"UGX",
              "rate":100000000,"effectiveDate":"%s"}]}
            """.formatted(institutionId, LocalDate.now()))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("FX rate must be positive and fit DECIMAL(14,6)");
        verifyNoInteractions(rates);
    }
}
