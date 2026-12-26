package com.reunitenet.web;

import com.reunitenet.persistence.UserAccountEntity;

import java.time.Instant;

/** An account as an administrator sees it. The password hash never leaves the server. */
public record AccountView(String username, String fullName, String email, String role, String roleLabel,
                          boolean active, boolean locked, Instant lastLogin) {

    static AccountView of(UserAccountEntity u) {
        return new AccountView(u.getUsername(), u.getFullName(), u.getEmail(), u.getRole().name(), u.getRole().getLabel(),
                u.isActive(), u.isLocked(), u.getLastLogin());
    }
}
