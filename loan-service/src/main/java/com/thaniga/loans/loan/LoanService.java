package com.thaniga.loans.loan;

import com.thaniga.loans.loan.LoanDtos.ApplyRequest;
import com.thaniga.loans.loan.LoanDtos.DecisionRequest;
import com.thaniga.loans.loan.LoanDtos.InstallmentView;
import com.thaniga.loans.loan.LoanDtos.LoanDetail;
import com.thaniga.loans.loan.LoanDtos.LoanSummary;
import com.thaniga.loans.loan.LoanDtos.Quote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class LoanService {

    /** A customer's EMIs, including the new one, may use at most this share of monthly income. */
    static final BigDecimal MAX_EMI_PERCENT = new BigDecimal("50");

    private final LoanRepository loans;
    private final UserClient userClient;
    private final OutboxRepository outbox;
    private final JsonMapper json;

    public LoanService(LoanRepository loans, UserClient userClient, OutboxRepository outbox, JsonMapper json) {
        this.loans = loans;
        this.userClient = userClient;
        this.outbox = outbox;
        this.json = json;
    }

    public Quote quote(LoanType type, BigDecimal amount, int months) {
        checkLimits(type, amount, months);
        BigDecimal payable = EmiCalculator.schedule(amount, type.annualRate, months).stream()
                .map(EmiCalculator.Row::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Quote(EmiCalculator.emi(amount, type.annualRate, months), payable.subtract(amount), payable);
    }

    // Not @Transactional: a database connection shouldn't be held during the call to user-service.
    public LoanSummary apply(Long customerId, String bearerToken, ApplyRequest request) {
        checkLimits(request.type(), request.amount(), request.termMonths());
        var applicant = userClient.getUser(customerId, bearerToken);
        Loan loan = new Loan(customerId, applicant.fullName(), applicant.monthlyIncome(),
                request.type(), request.amount(), request.termMonths(), request.purpose().trim());
        return LoanSummary.from(loans.save(loan));
    }

    @Transactional(readOnly = true)
    public List<LoanSummary> forCustomer(Long customerId) {
        return loans.findByCustomerIdOrderByIdDesc(customerId).stream().map(LoanSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanSummary> all(LoanStatus status) {
        var found = status == null ? loans.findAllByOrderByIdDesc() : loans.findByStatusOrderById(status);
        return found.stream().map(LoanSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public LoanDetail detail(Long loanId, Long userId, boolean officer) {
        Loan loan = loans.findById(loanId).orElseThrow(LoanService::notFound);
        if (!officer) {
            checkOwner(loan, userId);
        }
        return toDetail(loan);
    }

    @Transactional
    public LoanDetail decide(Long loanId, Long officerId, DecisionRequest request) {
        var customerLoans = loans.lockAllOfSameCustomer(loanId);
        Loan loan = customerLoans.stream().filter(l -> l.getId().equals(loanId)).findFirst()
                .orElseThrow(LoanService::notFound);
        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a pending loan can be decided");
        }
        // Added up from the locked rows, which are always the latest, rather than with a second query.
        BigDecimal activeEmi = customerLoans.stream().filter(l -> l.getStatus() == LoanStatus.APPROVED)
                .map(Loan::getEmi).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal percent = percentOfIncome(activeEmi.add(loan.getEmi()), loan);
        if (request.approve()) {
            if (percent.compareTo(MAX_EMI_PERCENT) > 0) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                        "EMIs would be " + percent + "% of income. The limit is " + MAX_EMI_PERCENT + "%");
            }
            loan.approve(officerId, request.remarks().trim());
        } else {
            loan.reject(officerId, request.remarks().trim());
        }
        // Same transaction as the decision: either both are saved or neither is.
        var event = new LoanDecided(UUID.randomUUID().toString(), loanId, loan.getCustomerId(), loan.getType(),
                loan.getPrincipal(), request.approve(), loan.getRemarks());
        outbox.save(new OutboxMessage(loanId.toString(), json.writeValueAsString(event)));
        return toDetail(loan, percent);
    }

    /** Pays the next unpaid instalment. No money moves: this is a demo, not a payment integration. */
    @Transactional
    public LoanDetail payNext(Long loanId, Long customerId) {
        Loan loan = loans.findForUpdate(loanId).orElseThrow(LoanService::notFound);
        checkOwner(loan, customerId);
        if (loan.getStatus() != LoanStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This loan has no payments due");
        }
        var unpaid = loan.getInstallments().stream().filter(i -> !i.isPaid()).toList();
        unpaid.getFirst().pay();
        if (unpaid.size() == 1) {
            loan.close();
        }
        return toDetail(loan);
    }

    private LoanDetail toDetail(Loan loan) {
        return toDetail(loan, emiPercent(loan));
    }

    private static LoanDetail toDetail(Loan loan, BigDecimal emiPercent) {
        return new LoanDetail(LoanSummary.from(loan), loan.getPurpose(), loan.getMonthlyIncome(), emiPercent,
                loan.getDecidedAt(), loan.getRemarks(),
                loan.getInstallments().stream().map(InstallmentView::from).toList());
    }

    private BigDecimal emiPercent(Loan loan) {
        BigDecimal active = loans.totalEmi(loan.getCustomerId(), LoanStatus.APPROVED);
        // An approved loan is already part of the total.
        BigDecimal total = loan.getStatus() == LoanStatus.APPROVED ? active : active.add(loan.getEmi());
        return percentOfIncome(total, loan);
    }

    private static BigDecimal percentOfIncome(BigDecimal totalEmi, Loan loan) {
        return totalEmi.multiply(BigDecimal.valueOf(100)).divide(loan.getMonthlyIncome(), 1, RoundingMode.HALF_UP);
    }

    private static void checkLimits(LoanType type, BigDecimal amount, int months) {
        if (amount.compareTo(type.minAmount) < 0 || amount.compareTo(type.maxAmount) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Amount must be between " + type.minAmount + " and " + type.maxAmount);
        }
        if (months < LoanType.MIN_MONTHS || months > type.maxMonths) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Term must be between " + LoanType.MIN_MONTHS + " and " + type.maxMonths + " months");
        }
    }

    /** Someone else's loan looks the same as a missing one, so IDs can't be probed. */
    private static void checkOwner(Loan loan, Long userId) {
        if (!loan.getCustomerId().equals(userId)) {
            throw notFound();
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found");
    }
}
