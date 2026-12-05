package com.server.TIMS.institutionalops.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayrollCalculationServiceTest {
    private static final String PAYE_BANDS = "235000:0,335000:0.1,410000:0.2,2147483647:0.3";

    @Test
    void acceptsOvertimeMultiplierAboveOne() {
        assertDoesNotThrow(() -> new PayrollCalculationService(
            null, null, null, null, null, null,
            PAYE_BANDS, new BigDecimal("0.05"), BigDecimal.ZERO, new BigDecimal("1.5")
        ));
    }

    @Test
    void rejectsNegativeOvertimeMultiplier() {
        assertThrows(IllegalArgumentException.class, () -> new PayrollCalculationService(
            null, null, null, null, null, null,
            PAYE_BANDS, new BigDecimal("0.05"), BigDecimal.ZERO, new BigDecimal("-0.1")
        ));
    }
}
