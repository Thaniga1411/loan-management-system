package com.thaniga.loans.loan;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class LoanDtos {
    private LoanDtos() { }

    public record ApplyRequest(
            @NotNull LoanType type,
            @NotNull @Digits(integer = 13, fraction = 2) BigDecimal amount,
            @NotNull Integer termMonths,
            @NotBlank @Size(max = 300) String purpose) { }

    public record DecisionRequest(@NotNull Boolean approve, @NotBlank @Size(max = 300) String remarks) { }

    public record Product(LoanType type, BigDecimal annualRate, BigDecimal minAmount, BigDecimal maxAmount,
                          int minMonths, int maxMonths) {
        static Product from(LoanType t) {
            return new Product(t, t.annualRate, t.minAmount, t.maxAmount, LoanType.MIN_MONTHS, t.maxMonths);
        }
    }

    public record Quote(BigDecimal emi, BigDecimal totalInterest, BigDecimal totalPayable) { }

    public record LoanSummary(Long id, String customerName, LoanType type, BigDecimal amount, BigDecimal annualRate,
                              int termMonths, BigDecimal emi, LoanStatus status, Instant appliedAt) {
        static LoanSummary from(Loan l) {
            return new LoanSummary(l.getId(), l.getCustomerName(), l.getType(), l.getPrincipal(), l.getAnnualRate(),
                    l.getTermMonths(), l.getEmi(), l.getStatus(), l.getAppliedAt());
        }
    }

    public record InstallmentView(int number, LocalDate dueDate, BigDecimal amount, BigDecimal principal,
                                  BigDecimal interest, BigDecimal balance, Instant paidAt) {
        static InstallmentView from(Installment i) {
            return new InstallmentView(i.getNumber(), i.getDueDate(), i.getAmount(), i.getPrincipalPart(),
                    i.getInterestPart(), i.getBalanceAfter(), i.getPaidAt());
        }
    }

    /** emiToIncomePercent includes the customer's other active loans. */
    public record LoanDetail(LoanSummary loan, String purpose, BigDecimal monthlyIncome, BigDecimal emiToIncomePercent,
                             Instant decidedAt, String remarks, List<InstallmentView> installments) { }
}
