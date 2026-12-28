package com.thaniga.loans.loan;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Reducing-balance loan maths. BigDecimal throughout, because double cannot hold money exactly. */
public final class EmiCalculator {

    private static final MathContext MC = MathContext.DECIMAL64;
    private static final BigDecimal MONTHS_TIMES_PERCENT = new BigDecimal("1200");

    private EmiCalculator() { }

    public record Row(int number, BigDecimal amount, BigDecimal principal, BigDecimal interest, BigDecimal balance) { }

    /** EMI = P * r * (1 + r)^n / ((1 + r)^n - 1), where r is the monthly rate and n the number of months. */
    public static BigDecimal emi(BigDecimal principal, BigDecimal annualRate, int months) {
        if (annualRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        BigDecimal r = annualRate.divide(MONTHS_TIMES_PERCENT, MC);
        BigDecimal growth = BigDecimal.ONE.add(r).pow(months, MC);
        return principal.multiply(r, MC).multiply(growth, MC)
                .divide(growth.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }

    /** The last instalment absorbs the rounding difference, so the balance always ends at exactly zero. */
    public static List<Row> schedule(BigDecimal principal, BigDecimal annualRate, int months) {
        BigDecimal emi = emi(principal, annualRate, months);
        BigDecimal balance = principal.setScale(2, RoundingMode.HALF_UP);
        List<Row> rows = new ArrayList<>(months);
        for (int n = 1; n <= months; n++) {
            BigDecimal interest = balance.multiply(annualRate).divide(MONTHS_TIMES_PERCENT, 2, RoundingMode.HALF_UP);
            BigDecimal principalPart = n == months ? balance : emi.subtract(interest);
            balance = balance.subtract(principalPart);
            rows.add(new Row(n, principalPart.add(interest), principalPart, interest, balance));
        }
        return rows;
    }
}
