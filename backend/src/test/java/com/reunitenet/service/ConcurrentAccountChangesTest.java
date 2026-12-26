package com.reunitenet.service;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.persistence.UserAccountEntity;
import com.reunitenet.persistence.UserAccountRepository;
import com.reunitenet.security.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Changes to accounts at the same moment. Not @Transactional: each side needs its own real transaction. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrentAccountChangesTest {
    private final UserAdminService admins;
    private final UserAccountRepository users;
    private final TransactionTemplate tx;
    private final JdbcTemplate jdbc;

    @Autowired
    ConcurrentAccountChangesTest(UserAdminService admins, UserAccountRepository users, TransactionTemplate tx, JdbcTemplate jdbc) {
        this.admins = admins;
        this.users = users;
        this.tx = tx;
        this.jdbc = jdbc;
    }

    @BeforeEach
    void addSecondAdmin() { users.save(new UserAccountEntity("admin2", "Second Admin", null, Role.ADMIN, "x")); }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM user_account WHERE username = 'admin2'");
        jdbc.update("UPDATE user_account SET active = TRUE, token_version = 0 WHERE username = 'admin'");
        TestData.deleteCasesAndSurvivors(jdbc);
    }

    private static void signInAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(username, null, Role.ADMIN.authorities()));
    }

    @Test
    void twoAdministratorsCannotDisableEachOther() throws Exception {
        for (int round = 0; round < 10; round++) {
            CyclicBarrier start = new CyclicBarrier(2);
            try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
                Future<Boolean> a = pool.submit(disable("admin", "admin2", start));
                Future<Boolean> b = pool.submit(disable("admin2", "admin", start));
                assertTrue(a.get(20, TimeUnit.SECONDS) ^ b.get(20, TimeUnit.SECONDS), "exactly one of them wins");
            }
            assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM user_account WHERE role = 'ADMIN' AND active", Integer.class));
            jdbc.update("UPDATE user_account SET active = TRUE WHERE role = 'ADMIN'");
        }
    }

    /** True if it worked, false if the other administrator was first. */
    private Callable<Boolean> disable(String actor, String target, CyclicBarrier start) {
        return () -> {
            signInAs(actor);
            start.await(10, TimeUnit.SECONDS);
            try {
                admins.disable(actor, target);
                return true;
            } catch (AccountConflictException e) {
                return false;
            }
        };
    }

    @Test
    void aSignInAtTheSameMomentDoesNotUndoDisabling() throws Exception {
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            tx.executeWithoutResult(signIn -> {
                UserAccountEntity stale = users.findById("admin2").orElseThrow();      // read while still active
                Future<?> disabled = pool.submit(() -> {
                    signInAs("admin");
                    admins.disable("admin", "admin2");
                });
                assertDoesNotThrow(() -> disabled.get(20, TimeUnit.SECONDS));
                stale.recordSuccess(Instant.now());                                    // saved after the disabling
            });
        }
        UserAccountEntity saved = users.findById("admin2").orElseThrow();
        assertNotNull(saved.getLastLogin());
        assertFalse(saved.isActive());
    }
}
