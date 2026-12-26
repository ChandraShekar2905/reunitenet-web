package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Administrators manage accounts; what they change counts from the user's very next request. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class UserManagementTest {
    private final MockMvc mvc;
    private final EntityManager em;
    private final JwtEncoder encoder;

    @Autowired
    UserManagementTest(MockMvc mvc, EntityManager em, JwtEncoder encoder) {
        this.mvc = mvc;
        this.em = em;
        this.encoder = encoder;
    }

    private ResultActions admin(String path, String json) throws Exception { return send(Role.ADMIN, path, json); }

    /** Flushes and clears after each request, as if it had its own persistence context like in the real app. */
    private ResultActions send(Role role, String path, String json) throws Exception {
        ResultActions result = mvc.perform(post("/api/users" + path).contentType(MediaType.APPLICATION_JSON).content(json).with(as(role)));
        em.flush();
        em.clear();
        return result;
    }

    private ResultActions login(String username, String password) throws Exception {
        ResultActions result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"}"));
        em.flush();
        em.clear();
        return result;
    }

    private String token(String username, String password) throws Exception {
        return JsonPath.read(login(username, password).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions casesWith(String token) throws Exception {
        return mvc.perform(get("/api/cases").header("Authorization", "Bearer " + token));
    }

    private static String newUser(String username, String password) {
        return "{\"username\": \"" + username + "\", \"fullName\": \"Dana Lee\", \"email\": \"dana@example.org\", "
                + "\"role\": \"VOLUNTEER\", \"password\": \"" + password + "\"}";
    }

    // ---------------------------------------------------------------- reading and adding

    @Test
    void theListShowsAccountsButNoPasswordHash() throws Exception {
        mvc.perform(get("/api/users").with(as(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", contains("admin", "coordinator", "volunteer")))
                .andExpect(jsonPath("$[1].roleLabel").value("Coordinator"))
                .andExpect(jsonPath("$[1].active").value(true))
                .andExpect(jsonPath("$[1].locked").value(false))
                .andExpect(content().string(not(containsStringIgnoringCase("password"))));
    }

    @Test
    void theRolesComeWithTheirPermissions() throws Exception {
        mvc.perform(get("/api/users/roles").with(as(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].role", contains("ADMIN", "COORDINATOR", "VOLUNTEER")))
                .andExpect(jsonPath("$[0].permissions", hasItem("MANAGE_USERS")))
                .andExpect(jsonPath("$[1].permissions", not(hasItem("MANAGE_USERS"))));
    }

    @Test
    void aNewUserCanSignIn() throws Exception {
        admin("", newUser(" Dana.Lee ", "relief2026"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("dana.lee"));               // trimmed, lower case
        casesWith(token("dana.lee", "relief2026")).andExpect(status().isOk());
        admin("", newUser("DANA.LEE", "relief2026")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That username is already taken."));
    }

    @ParameterizedTest
    @CsvSource({"ab,relief2026,Username", "has space,relief2026,Username", "dana,short1,Password", "dana,onlyletters,Password",
            "dana,12345678,Password",
            "dana,a1234567890123456789012345678901234567890123456789012345678901234567890123,Password"})
    void badUsernamesAndPasswordsAreRefusedWithAReason(String username, String password, String reason) throws Exception {
        admin("", newUser(username, password)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith(reason)));
    }

    @Test
    void incompleteRequestsAreRefused() throws Exception {
        admin("", "{\"username\": \"dana\"}").andExpect(status().isBadRequest());
        admin("/volunteer/role", "{\"role\": \"KING\"}").andExpect(status().isBadRequest());
        admin("/volunteer/role", "{}").andExpect(status().isBadRequest());
        admin("/volunteer/password", "{}").andExpect(status().isBadRequest());
        admin("/nobody/disable", "").andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- changes count at once

    @Test
    void disablingEndsTheSessionAndEnablingDoesNotReviveIt() throws Exception {
        String token = token("volunteer", "test-volunteer-pw");
        casesWith(token).andExpect(status().isOk());

        admin("/volunteer/disable", "").andExpect(jsonPath("$.active").value(false));
        casesWith(token).andExpect(status().isUnauthorized());
        login("volunteer", "test-volunteer-pw").andExpect(status().isUnauthorized());

        admin("/volunteer/enable", "").andExpect(jsonPath("$.active").value(true));
        casesWith(token).andExpect(status().isUnauthorized());
        casesWith(token("volunteer", "test-volunteer-pw")).andExpect(status().isOk());
    }

    @Test
    void aNewRoleEndsTheSessionThatHadTheOldOne() throws Exception {
        String token = token("coordinator", "test-coordinator-pw");
        admin("/coordinator/role", "{\"role\": \"VOLUNTEER\"}").andExpect(jsonPath("$.role").value("VOLUNTEER"));
        casesWith(token).andExpect(status().isUnauthorized());
        login("coordinator", "test-coordinator-pw").andExpect(jsonPath("$.user.permissions", not(hasItem("CONFIRM_MATCH"))));
    }

    @Test
    void aNewPasswordReplacesTheOldOneAndEndsTheSession() throws Exception {
        String token = token("volunteer", "test-volunteer-pw");
        admin("/volunteer/password", "{\"password\": \"brand-new-1\"}").andExpect(status().isOk());
        casesWith(token).andExpect(status().isUnauthorized());
        login("volunteer", "test-volunteer-pw").andExpect(status().isUnauthorized());
        login("volunteer", "brand-new-1").andExpect(status().isOk());
    }

    @Test
    void unlockingLetsSomeoneTryAgain() throws Exception {
        for (int i = 0; i < 5; i++) login("volunteer", "wrong");
        login("volunteer", "test-volunteer-pw").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").with(as(Role.ADMIN))).andExpect(jsonPath("$[2].locked").value(true));
        admin("/volunteer/unlock", "").andExpect(jsonPath("$.locked").value(false));
        login("volunteer", "test-volunteer-pw").andExpect(status().isOk());
    }

    @Test
    void tokensFromBeforeVersionsExistedStillWorkUntilTheAccountChanges() throws Exception {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("volunteer").claim("role", "VOLUNTEER")
                .expiresAt(Instant.now().plusSeconds(600)).build();
        String old = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        casesWith(old).andExpect(status().isOk());
        admin("/volunteer/password", "{\"password\": \"brand-new-1\"}");
        casesWith(old).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordsDoNotEndASessionThatIsOpen() throws Exception {
        String token = token("volunteer", "test-volunteer-pw");
        for (int i = 0; i < 5; i++) login("volunteer", "wrong");
        casesWith(token).andExpect(status().isOk());                 // or anyone could sign other people out
    }

    // ---------------------------------------------------------------- limits

    @Test
    void administratorsCannotChangeTheirOwnAccount() throws Exception {
        for (String path : new String[]{"/admin/disable", "/ADMIN/disable", "/admin/enable", "/admin/unlock"})
            admin(path, "").andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("You cannot change your own account."));
        admin("/admin/role", "{\"role\": \"VOLUNTEER\"}").andExpect(status().isConflict());
        admin("/admin/password", "{\"password\": \"brand-new-1\"}").andExpect(status().isConflict());
    }

    @Test
    void onlyAdministratorsManageUsers() throws Exception {
        for (Role role : new Role[]{Role.COORDINATOR, Role.VOLUNTEER}) {
            mvc.perform(get("/api/users").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(get("/api/users/roles").with(as(role))).andExpect(status().isForbidden());
            send(role, "", newUser("dana", "relief2026")).andExpect(status().isForbidden());
            send(role, "/volunteer/role", "{\"role\": \"ADMIN\"}").andExpect(status().isForbidden());
            send(role, "/volunteer/password", "{\"password\": \"brand-new-1\"}").andExpect(status().isForbidden());
            for (String action : new String[]{"disable", "enable", "unlock"})
                send(role, "/volunteer/" + action, "").andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void changesAreAuditedWithoutThePasswordAndOnlyWhenSomethingChanged() throws Exception {
        admin("", newUser("dana", "relief2026"));
        admin("/dana/role", "{\"role\": \"COORDINATOR\"}");
        admin("/dana/role", "{\"role\": \"COORDINATOR\"}");           // already is
        admin("/dana/password", "{\"password\": \"brand-new-1\"}");
        admin("/dana/disable", "");
        admin("/dana/enable", "");
        admin("/dana/unlock", "");                                   // was not locked
        mvc.perform(get("/api/audit?type=USER").with(as(Role.ADMIN)))
                .andExpect(jsonPath("$.entries[*].description", contains("Enable user dana", "Disable user dana",
                        "Reset password of dana", "Change role of dana to Coordinator", "Add user dana (Volunteer)")))
                .andExpect(jsonPath("$.entries[0].username").value("admin"));
    }
}
