package com.thaniga.loans.loan;

import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

/** Calls user-service. Feign finds its address through Eureka and load-balances between instances. */
@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/users/{id}")
    Applicant getUser(@PathVariable("id") Long id, @RequestHeader(HttpHeaders.AUTHORIZATION) String bearerToken);

    record Applicant(Long id, String fullName, BigDecimal monthlyIncome) { }
}
