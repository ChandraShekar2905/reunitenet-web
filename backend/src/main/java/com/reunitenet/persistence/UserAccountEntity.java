package com.reunitenet.persistence;

import com.reunitenet.security.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A user who can sign in. Only a BCrypt hash of the password is stored (the hash includes its own salt). */
@Entity
@Table(name = "user_account")
public class UserAccountEntity {
    public static final int MAX_FAILED_ATTEMPTS = 5;

    @Id
    private String username;
    private String fullName;
    private String email;

    @Enumerated(EnumType.STRING)
    private Role role;

    private boolean active;
    private String passwordHash;
    private int failedAttempts;
    private Instant lastLogin;

    protected UserAccountEntity() { }

    public UserAccountEntity(String username, String fullName, String email, Role role, String passwordHash) {
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.passwordHash = passwordHash;
        this.active = true;
    }

    public boolean isLocked() { return failedAttempts >= MAX_FAILED_ATTEMPTS; }

    public void recordFailure() { failedAttempts++; }

    public void recordSuccess(Instant at) {
        failedAttempts = 0;
        lastLogin = at;
    }

    public String getUsername()     { return username; }
    public String getFullName()     { return fullName; }
    public String getEmail()        { return email; }
    public Role getRole()           { return role; }
    public boolean isActive()       { return active; }
    public String getPasswordHash() { return passwordHash; }
    public int getFailedAttempts()  { return failedAttempts; }
    public Instant getLastLogin()   { return lastLogin; }
}
