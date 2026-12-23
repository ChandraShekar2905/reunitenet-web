package com.reunitenet.security;

import com.reunitenet.persistence.UserAccountEntity;
import com.reunitenet.persistence.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the three demo accounts of the legacy app at startup, but only those whose password is configured,
 * and never overwrites an existing account. An ApplicationRunner runs once, after the app has started.
 */
@Component
public class DemoUserSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final SecurityProperties props;

    public DemoUserSeeder(UserAccountRepository users, PasswordEncoder encoder, SecurityProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        SecurityProperties.Demo demo = props.demo();
        seed("admin", "Avery Admin", "admin@reunitenet.com", Role.ADMIN, demo.adminPassword());
        seed("coordinator", "Jordan Rivera", "coordinator@reunitenet.com", Role.COORDINATOR, demo.coordinatorPassword());
        seed("volunteer", "Sam Patel", "volunteer@reunitenet.com", Role.VOLUNTEER, demo.volunteerPassword());
    }

    private void seed(String username, String fullName, String email, Role role, String password) {
        if (password == null || password.isBlank() || users.existsById(username)) return;
        users.save(new UserAccountEntity(username, fullName, email, role, encoder.encode(password)));
        log.info("Created demo account '{}' ({})", username, role.getLabel());
    }
}
