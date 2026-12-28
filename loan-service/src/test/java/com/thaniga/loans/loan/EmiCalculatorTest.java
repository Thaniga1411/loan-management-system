package com.thaniga.loans.loan;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EmiCalculatorTest {

    // Published textbook values: 1,00,000 at 12% for 12 months is 8,884.88.
    @ParameterizedTest
    @CsvSource({"100000, 12, 12, 8884.88", "120000, 0, 12, 10000.00", "100000, 12, 1, 101000.00"})
    void matchesKnownValues(BigDecimal principal, BigDecimal rate, int months, BigDecimal expected) {
        assertThat(EmiCalculator.emi(principal, rate, months)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"100000, 12.5, 24", "10000, 12.5, 6", "20000000, 8.5, 360", "333333.33, 9.5, 84"})
    void scheduleRepaysExactlyThePrincipal(BigDecimal principal, BigDecimal rate, int months) {
        var rows = EmiCalculator.schedule(principal, rate, months);
        assertThat(rows).hasSize(months);
        assertThat(rows.stream().map(EmiCalculator.Row::principal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(principal);
        assertThat(rows.getLast().balance()).isEqualByComparingTo("0");
        assertThat(rows).allSatisfy(r -> assertThat(r.principal()).isPositive());
    }

    @Test
    void interestFallsAsTheBalanceFalls() {
        var rows = EmiCalculator.schedule(new BigDecimal("100000"), new BigDecimal("12"), 12);
        assertThat(rows.getFirst().interest()).isEqualByComparingTo("1000");
        assertThat(rows.getLast().interest()).isLessThan(rows.getFirst().interest());
    }
}
