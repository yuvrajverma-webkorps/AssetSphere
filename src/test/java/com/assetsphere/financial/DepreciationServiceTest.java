package com.assetsphere.financial;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DepreciationServiceTest {

    private final DepreciationService service = new DepreciationService();

    @Test
    void computesStraightLineBookValueByFullYears() {
        assertEquals(new BigDecimal("640.00"),
            service.bookValue(new BigDecimal("1000.00"),
                new BigDecimal("100.00"),
                5,
                LocalDate.of(2021, 1, 1),
                LocalDate.of(2023, 1, 1)));
    }

    @Test
    void floorsValueAtResidualAfterUsefulLife() {
        assertEquals(new BigDecimal("100.00"),
            service.bookValue(new BigDecimal("1000"),
                new BigDecimal("100"),
                5,
                LocalDate.of(2010, 1, 1),
                LocalDate.of(2026, 1, 1)));
    }

    @Test
    void rejectsInvalidFinancialAssumptions() {
        assertThrows(IllegalArgumentException.class,
            () -> service.bookValue(new BigDecimal("100"),
                new BigDecimal("120"),
                5,
                LocalDate.now(),
                LocalDate.now()));
    }
}
