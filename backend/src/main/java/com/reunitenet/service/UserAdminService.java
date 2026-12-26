package com.reunitenet.service;

import com.reunitenet.audit.ActionPerformed;
import com.reunitenet.audit.ActionType;
import com.reunitenet.persistence.UserAccountEntity;
import com.reunitenet.persistence.UserAccountRepository;
import com.reunitenet.security.Role;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * An administrator's work on accounts. Accounts are disabled, never deleted: the audit trail names people by username,
 * so a username must not become free for someone else.
 * "actor" is the username of the administrator making the change.
 */
@Service
@PreAuthorize("hasAuthority('MANAGE_USERS')")
public class UserAdminService {
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,30}");
    private static final int MAX_PASSWORD_BYTES = 72;                 // BCrypt cannot use more

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher events;

    public UserAdminService(UserAccountRepository users, PasswordEncoder encoder, ApplicationEventPublisher events) {
        this.users = users;
        this.encoder = encoder;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<UserAccountEntity> list() { return users.findAll(Sort.by("username")); }

    @Transactional
    public UserAccountEntity create(String actor, String username, String fullName, String email, Role role, String password) {
        requireActiveAdmin(actor);
        String name = normalize(username);
        if (!USERNAME.matcher(name).matches())
            throw new InvalidAccountException("Username must be 3-30 letters, digits, dots, dashes or underscores.");
        checkPassword(password);
        if (users.existsById(name)) throw new AccountConflictException("That username is already taken.");
        UserAccountEntity user = users.save(new UserAccountEntity(name, fullName.trim(),
                email == null || email.isBlank() ? null : email.trim(), role, encoder.encode(password)));
        record("Add user " + name + " (" + role.getLabel() + ")");
        return user;
    }

    @Transactional
    public UserAccountEntity changeRole(String actor, String username, Role role) {
        UserAccountEntity user = othersAccount(actor, username);
        if (user.getRole() != role) {
            user.changeRole(role);
            record("Change role of " + user.getUsername() + " to " + role.getLabel());
        }
        return user;
    }

    @Transactional
    public UserAccountEntity disable(String actor, String username) {
        UserAccountEntity user = othersAccount(actor, username);
        if (user.isActive()) {
            user.disable();
            record("Disable user " + user.getUsername());
        }
        return user;
    }

    @Transactional
    public UserAccountEntity enable(String actor, String username) {
        UserAccountEntity user = othersAccount(actor, username);
        if (!user.isActive()) {
            user.enable();
            record("Enable user " + user.getUsername());
        }
        return user;
    }

    /** Lets someone try again after too many wrong passwords. */
    @Transactional
    public UserAccountEntity unlock(String actor, String username) {
        UserAccountEntity user = othersAccount(actor, username);
        if (user.isLocked()) {
            user.unlock();
            record("Unlock user " + user.getUsername());
        }
        return user;
    }

    @Transactional
    public UserAccountEntity resetPassword(String actor, String username, String password) {
        UserAccountEntity user = othersAccount(actor, username);
        checkPassword(password);
        user.changePassword(encoder.encode(password));
        record("Reset password of " + user.getUsername());
        return user;
    }

    /**
     * Nobody changes their own account here. As the actor is always an active administrator, this also means
     * that at least one is left after every change.
     */
    private UserAccountEntity othersAccount(String actor, String username) {
        requireActiveAdmin(actor);
        String name = normalize(username);
        if (name.equals(actor)) throw new AccountConflictException("You cannot change your own account.");
        return users.findById(name).orElseThrow(() -> new UserNotFoundException(name));
    }

    /**
     * Locks the administrators' rows until the transaction ends, so changes to accounts happen one after the other.
     * Without it, two administrators could disable each other at the same moment and leave none.
     */
    private void requireActiveAdmin(String actor) {
        if (users.lockActive(Role.ADMIN).stream().noneMatch(a -> a.getUsername().equals(actor)))
            throw new AccountConflictException("Your account is no longer an active administrator.");
    }

    private static String normalize(String username) { return username.trim().toLowerCase(Locale.ROOT); }

    private static void checkPassword(String p) {
        if (p.length() < 8 || p.chars().noneMatch(Character::isLetter) || p.chars().noneMatch(Character::isDigit))
            throw new InvalidAccountException("Password must be at least 8 characters and contain letters and digits.");
        if (p.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES)
            throw new InvalidAccountException("Password is too long: use at most " + MAX_PASSWORD_BYTES + " characters.");
    }

    private void record(String description) {
        events.publishEvent(new ActionPerformed(ActionType.USER, null, description));
    }
}
