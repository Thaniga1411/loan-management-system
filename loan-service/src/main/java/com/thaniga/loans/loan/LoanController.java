package com.thaniga.loans.loan;

import com.thaniga.loans.loan.LoanDtos.ApplyRequest;
import com.thaniga.loans.loan.LoanDtos.DecisionRequest;
import com.thaniga.loans.loan.LoanDtos.LoanDetail;
import com.thaniga.loans.loan.LoanDtos.LoanSummary;
import com.thaniga.loans.loan.LoanDtos.Product;
import com.thaniga.loans.loan.LoanDtos.Quote;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @GetMapping("/products")
    List<Product> products() {
        return Arrays.stream(LoanType.values()).map(Product::from).toList();
    }

    @GetMapping("/quote")
    Quote quote(@RequestParam("type") LoanType type, @RequestParam("amount") BigDecimal amount,
                @RequestParam("termMonths") int termMonths) {
        return service.quote(type, amount, termMonths);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    LoanSummary apply(@Valid @RequestBody ApplyRequest request, JwtAuthenticationToken auth) {
        return service.apply(userId(auth), "Bearer " + auth.getToken().getTokenValue(), request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    List<LoanSummary> mine(Authentication auth) {
        return service.forCustomer(userId(auth));
    }

    @GetMapping
    @PreAuthorize("hasRole('OFFICER')")
    List<LoanSummary> all(@RequestParam(name = "status", required = false) LoanStatus status) {
        return service.all(status);
    }

    @GetMapping("/{id}")
    LoanDetail detail(@PathVariable("id") Long id, Authentication auth) {
        boolean officer = auth.getAuthorities().stream().anyMatch(a -> "ROLE_OFFICER".equals(a.getAuthority()));
        return service.detail(id, userId(auth), officer);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('OFFICER')")
    LoanDetail decide(@PathVariable("id") Long id, @Valid @RequestBody DecisionRequest request, Authentication auth) {
        return service.decide(id, userId(auth), request);
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasRole('CUSTOMER')")
    LoanDetail payNext(@PathVariable("id") Long id, Authentication auth) {
        return service.payNext(id, userId(auth));
    }

    private static Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
