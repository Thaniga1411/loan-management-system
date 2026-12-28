package com.thaniga.loans.loan;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Optimistic lock: two officers cannot both decide the same loan. */
    @Version
    private long version;
    private Long customerId;
    private String customerName;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private LoanType type;
    private String purpose;
    private BigDecimal principal;
    private BigDecimal annualRate;
    private int termMonths;
    private BigDecimal emi;
    private BigDecimal monthlyIncome;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private LoanStatus status = LoanStatus.PENDING;
    private Instant appliedAt = Instant.now();
    private Instant decidedAt;
    private Long decidedBy;
    private String remarks;

    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number")
    private List<Installment> installments = new ArrayList<>();

    protected Loan() { }

    public Loan(Long customerId, String customerName, BigDecimal monthlyIncome,
                LoanType type, BigDecimal principal, int termMonths, String purpose) {
        this.customerId = customerId;
        this.customerName = customerName;
        this.monthlyIncome = monthlyIncome;
        this.type = type;
        this.principal = principal;
        this.annualRate = type.annualRate;
        this.termMonths = termMonths;
        this.purpose = purpose;
        this.emi = EmiCalculator.emi(principal, annualRate, termMonths);
    }

    void approve(Long officerId, String remarks) {
        decide(LoanStatus.APPROVED, officerId, remarks);
        LocalDate start = LocalDate.now();
        for (var row : EmiCalculator.schedule(principal, annualRate, termMonths)) {
            installments.add(new Installment(this, row, start.plusMonths(row.number())));
        }
    }

    void reject(Long officerId, String remarks) {
        decide(LoanStatus.REJECTED, officerId, remarks);
    }

    private void decide(LoanStatus outcome, Long officerId, String remarks) {
        this.status = outcome;
        this.decidedBy = officerId;
        this.decidedAt = Instant.now();
        this.remarks = remarks;
    }

    void close() {
        this.status = LoanStatus.CLOSED;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public LoanType getType() { return type; }
    public String getPurpose() { return purpose; }
    public BigDecimal getPrincipal() { return principal; }
    public BigDecimal getAnnualRate() { return annualRate; }
    public int getTermMonths() { return termMonths; }
    public BigDecimal getEmi() { return emi; }
    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public LoanStatus getStatus() { return status; }
    public Instant getAppliedAt() { return appliedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getRemarks() { return remarks; }
    public List<Installment> getInstallments() { return installments; }
}
