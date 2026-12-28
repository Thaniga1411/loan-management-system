package com.thaniga.loans.loan;

import java.math.BigDecimal;

/** eventId lets the receiver spot a message it has already handled. */
public record LoanDecided(String eventId, Long loanId, Long customerId, LoanType type, BigDecimal amount,
                          boolean approved, String remarks) {
    public static final String TOPIC = "loan-decisions";
}
