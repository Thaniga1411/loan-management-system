package com.thaniga.loans.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoanApiTest {

    private static final AtomicLong IDS = new AtomicLong(100);

    @Autowired MockMvc mvc;
    @MockitoBean UserClient userClient;
    private long customer;

    @BeforeEach
    void newCustomerEarningFiftyThousand() {
        customer = IDS.incrementAndGet();
        when(userClient.getUser(anyLong(), any()))
                .thenAnswer(call -> new UserClient.Applicant(call.getArgument(0), "Asha", new BigDecimal("50000")));
    }

    private static RequestPostProcessor as(long id, String role) {
        return jwt().jwt(j -> j.subject(Long.toString(id))).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private ResultActions apply(long amount, int months) throws Exception {
        return mvc.perform(post("/api/loans").with(as(customer, "CUSTOMER")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"type":"PERSONAL","amount":%d,"termMonths":%d,"purpose":"Laptop"}""".formatted(amount, months)));
    }

    private int applied(long amount, int months) throws Exception {
        return JsonPath.read(apply(amount, months).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions decide(int loanId, boolean approve) throws Exception {
        return mvc.perform(post("/api/loans/" + loanId + "/decision").with(as(1, "OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"approve\":" + approve + ",\"remarks\":\"Checked\"}"));
    }

    private ResultActions pay(int loanId, long who) throws Exception {
        return mvc.perform(post("/api/loans/" + loanId + "/payments").with(as(who, "CUSTOMER")));
    }

    @Test
    void loanGoesFromApplicationToClosed() throws Exception {
        int id = applied(60000, 6);
        pay(id, customer).andExpect(status().isConflict());
        decide(id, true).andExpect(status().isOk())
                .andExpect(jsonPath("$.loan.status").value("APPROVED"))
                .andExpect(jsonPath("$.installments.length()").value(6));
        for (int i = 0; i < 5; i++) {
            pay(id, customer).andExpect(status().isOk()).andExpect(jsonPath("$.loan.status").value("APPROVED"));
        }
        pay(id, customer).andExpect(status().isOk()).andExpect(jsonPath("$.loan.status").value("CLOSED"));
        pay(id, customer).andExpect(status().isConflict());
    }

    @Test
    void approvalCountsExistingLoansAgainstTheIncomeLimit() throws Exception {
        // Each loan costs about 17,800 a month: one fits within 25,000, two do not.
        int first = applied(200000, 12);
        int second = applied(200000, 12);
        decide(first, true).andExpect(status().isOk());
        decide(second, true).andExpect(status().isUnprocessableContent());
        decide(second, false).andExpect(status().isOk()).andExpect(jsonPath("$.loan.status").value("REJECTED"));
    }

    /** Two officers approve two loans of one customer at the same moment: only one may fit the income limit. */
    @RepeatedTest(10)
    void simultaneousApprovalsCannotPassTheIncomeLimit() throws Exception {
        int first = applied(200000, 12);
        int second = applied(200000, 12);
        try (var officers = Executors.newFixedThreadPool(2)) {
            var results = officers.invokeAll(List.of(
                    () -> decide(first, true).andReturn().getResponse().getStatus(),
                    () -> decide(second, true).andReturn().getResponse().getStatus()));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 422);
        }
    }

    @Test
    void aLoanCanBeDecidedOnlyOnce() throws Exception {
        int id = applied(60000, 12);
        decide(id, false).andExpect(status().isOk());
        decide(id, true).andExpect(status().isConflict());
    }

    @Test
    void customersCannotSeeOrPayEachOthersLoans() throws Exception {
        int id = applied(60000, 12);
        decide(id, true).andExpect(status().isOk());
        mvc.perform(get("/api/loans/" + id).with(as(999, "CUSTOMER"))).andExpect(status().isNotFound());
        pay(id, 999).andExpect(status().isNotFound());
        mvc.perform(get("/api/loans/mine").with(as(999, "CUSTOMER"))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rolesAreEnforced() throws Exception {
        int id = applied(60000, 12);
        mvc.perform(get("/api/loans").with(as(customer, "CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/loans/" + id + "/decision").with(as(customer, "CUSTOMER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"approve\":true,\"remarks\":\"me\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/loans/" + id)).andExpect(status().isUnauthorized());
    }

    @Test
    void amountAndTermLimitsAreChecked() throws Exception {
        apply(9999, 12).andExpect(status().isBadRequest());
        apply(1500001, 12).andExpect(status().isBadRequest());
        apply(60000, 61).andExpect(status().isBadRequest());
    }

    @Test
    void quoteIsPublic() throws Exception {
        mvc.perform(get("/api/loans/quote?type=PERSONAL&amount=100000&termMonths=12"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emi").value(8908.29));
    }

    @Test
    void applyingWhileUserServiceIsDownReturns503() throws Exception {
        when(userClient.getUser(anyLong(), any())).thenThrow(mock(FeignException.class));
        apply(60000, 12).andExpect(status().isServiceUnavailable());
    }
}
