package com.thaniga.loans.users;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserApiTest {

    @Autowired MockMvc mvc;

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions register(String email, String extra) throws Exception {
        return send("/api/auth/register", """
                {"fullName":"Asha","email":"%s","password":"Password1","monthlyIncome":50000%s}""".formatted(email, extra));
    }

    private String read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path).toString();
    }

    @Test
    void registeredUserCanLogInWithAnyEmailCaseAndReadOwnProfile() throws Exception {
        register("asha@example.com", "").andExpect(status().isCreated());
        var login = send("/api/auth/login", """
                {"email":"ASHA@example.com","password":"Password1"}""").andExpect(status().isOk());

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + read(login, "$.token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void signUpCannotCreateAnOfficer() throws Exception {
        register("sneaky@example.com", ",\"role\":\"OFFICER\"")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        register("twice@example.com", "").andExpect(status().isCreated());
        register("Twice@example.com", "").andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        for (String email : new String[] {"officer@example.com", "nobody@example.com"}) {
            send("/api/auth/login", """
                    {"email":"%s","password":"wrong-password"}""".formatted(email))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Wrong email or password"));
        }
    }

    @Test
    void customerCannotReadAnotherProfileButOfficerCan() throws Exception {
        String victimId = read(register("one@example.com", ""), "$.user.id");
        String otherToken = read(register("two@example.com", ""), "$.token");
        String officerToken = read(send("/api/auth/login", """
                {"email":"officer@example.com","password":"Officer@123"}"""), "$.token");

        mvc.perform(get("/api/users/" + victimId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users/" + victimId).header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());
    }

    @Test
    void invalidInputAndMissingOrBrokenTokensAreRejected() throws Exception {
        send("/api/auth/register", """
                {"fullName":"","email":"nope","password":"short","monthlyIncome":0}""")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer broken")).andExpect(status().isUnauthorized());
    }
}
