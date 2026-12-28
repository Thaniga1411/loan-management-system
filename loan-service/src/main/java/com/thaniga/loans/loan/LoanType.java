package com.thaniga.loans.loan;

import java.math.BigDecimal;

/** The products on offer. Sample figures, not a real bank's rates. */
public enum LoanType {
    PERSONAL("12.50", "10000", "1500000", 60),
    VEHICLE("9.50", "50000", "3000000", 84),
    EDUCATION("8.75", "50000", "5000000", 120),
    HOME("8.50", "500000", "20000000", 360);

    public static final int MIN_MONTHS = 6;

    public final BigDecimal annualRate;
    public final BigDecimal minAmount;
    public final BigDecimal maxAmount;
    public final int maxMonths;

    LoanType(String annualRate, String minAmount, String maxAmount, int maxMonths) {
        this.annualRate = new BigDecimal(annualRate);
        this.minAmount = new BigDecimal(minAmount);
        this.maxAmount = new BigDecimal(maxAmount);
        this.maxMonths = maxMonths;
    }
}
