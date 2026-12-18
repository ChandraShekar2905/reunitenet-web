package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Real sign-in and real tokens through the whole security filter chain.
 * Demo account passwords come from src/test/resources/config/application.properties.
 * @Transactional rolls back failed-attempt counters, so lockout tests do not lock the accounts for other tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class AuthSecurityTest {
    private final MockMvc mvc;

    @Autowired
    AuthSecurityTest(MockMvc mvc) { this.mvc = mvc; }

    private ResultActions login(String username, String password, String role) throws Exception {
        String roleField = role == null ? "" : ", \"role\": \"" + role + "\"";
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"" + roleField + "}"));
    }

    private String tokenFor(String username, String password) throws Exception {
        String body = login(username, password, null).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String bearer(String token) { return "Bearer " + token; }

    // ---------------------------------------------------------------- sign-in

    @Test
    void loginReturnsATokenThatOpensTheApi() throws Exception {
        login("Coordinator", "test-coordinator-pw", "COORDINATOR")          // usernames are case-insensitive
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("COORDINATOR"))
                .andExpect(jsonPath("$.user.permissions", hasItem("CONFIRM_MATCH")));

        String token = tokenFor("coordinator", "test-coordinator-pw");
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("coordinator"))
                .andExpect(jsonPath("$.fullName").value("Jordan Rivera"));
        mvc.perform(get("/api/cases").header("Authorization", bearer(token))).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordUnknownUserAndWrongRoleTabAllGetTheSameAnswer() throws Exception {
        for (ResultActions r : new ResultActions[]{
                login("coordinator", "wrong", null),
                login("nobody", "whatever", null),
                login("coordinator", "test-coordinator-pw", "ADMIN")}) {     // right password, wrong tab
            r.andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.detail").value("Sign-in failed: check your username, password and role."));
        }
    }

    @Test
    void fiveWrongPasswordsLockTheAccount() throws Exception {
        for (int i = 0; i < 5; i++) login("volunteer", "wrong", null).andExpect(status().isUnauthorized());
        login("volunteer", "test-volunteer-pw", null).andExpect(status().isUnauthorized());   // even the right one
    }

    @Test
    void aSuccessfulLoginResetsTheFailureCount() throws Exception {
        for (int i = 0; i < 4; i++) login("volunteer", "wrong", null);
        login("volunteer", "test-volunteer-pw", null).andExpect(status().isOk());
        for (int i = 0; i < 4; i++) login("volunteer", "wrong", null);
        login("volunteer", "test-volunteer-pw", null).andExpect(status().isOk());              // not locked
    }

    // ---------------------------------------------------------------- tokens

    @Test
    void theApiNeedsAValidToken() throws Exception {
        mvc.perform(get("/api/cases")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cases").header("Authorization", "Bearer not-a-jwt")).andExpect(status().isUnauthorized());
        String token = tokenFor("admin", "test-admin-pw");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";                    // signature no longer matches
        mvc.perform(get("/api/cases").header("Authorization", bearer(tampered))).andExpect(status().isUnauthorized());
    }

    @Test
    void healthStaysPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- role rules (legacy Role table)

    @Test
    void volunteersCannotImportOrDecideButCanFileReports() throws Exception {
        String volunteer = bearer(tokenFor("volunteer", "test-volunteer-pw"));
        mvc.perform(multipart("/api/imports").file(new MockMultipartFile("file", "x.csv", "text/plain", "x".getBytes()))
                        .header("Authorization", volunteer))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/cases/CASE-1/confirm").header("Authorization", volunteer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recordId\": \"RC-0042\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/cases/CASE-1/reunite").header("Authorization", volunteer))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/reports").header("Authorization", volunteer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Leo\", \"reporterName\": \"Hector\"}"))
                .andExpect(status().isCreated());
    }
}
