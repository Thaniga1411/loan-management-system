package com.thaniga.loans.loan;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "installments")
public class Installment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Loan loan;
    private int number;
    private LocalDate dueDate;
    private BigDecimal amount;
    private BigDecimal principalPart;
    private BigDecimal interestPart;
    private BigDecimal balanceAfter;
    private Instant paidAt;

    protected Installment() { }

    Installment(Loan loan, EmiCalculator.Row row, LocalDate dueDate) {
        this.loan = loan;
        this.number = row.number();
        this.dueDate = dueDate;
        this.amount = row.amount();
        this.principalPart = row.principal();
        this.interestPart = row.interest();
        this.balanceAfter = row.balance();
    }

    void pay() {
        this.paidAt = Instant.now();
    }

    boolean isPaid() { return paidAt != null; }
    public int getNumber() { return number; }
    public LocalDate getDueDate() { return dueDate; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getPrincipalPart() { return principalPart; }
    public BigDecimal getInterestPart() { return interestPart; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public Instant getPaidAt() { return paidAt; }
}
