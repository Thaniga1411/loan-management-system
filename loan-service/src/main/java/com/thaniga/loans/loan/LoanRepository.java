package com.thaniga.loans.loan;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByCustomerIdOrderByIdDesc(Long customerId);

    List<Loan> findByStatusOrderById(LoanStatus status);

    List<Loan> findAllByOrderByIdDesc();

    /** Bumps the loan's version even when only an instalment row changes, so two payments cannot collide. */
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> findForUpdate(@Param("id") Long id);

    /**
     * Locks every loan of this loan's customer until the transaction ends, so two approvals for one customer
     * happen one after the other. Without it, each could miss the other and together pass the income limit.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select l from Loan l
            where l.customerId = (select chosen.customerId from Loan chosen where chosen.id = :id)
            order by l.id""")
    List<Loan> lockAllOfSameCustomer(@Param("id") Long id);

    @Query("select coalesce(sum(l.emi), 0) from Loan l where l.customerId = :customerId and l.status = :status")
    BigDecimal totalEmi(@Param("customerId") Long customerId, @Param("status") LoanStatus status);
}
