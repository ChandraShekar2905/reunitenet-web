package com.reunitenet.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Typed settings bound from "reunitenet.security.*" properties (or the matching environment variables,
 * e.g. REUNITENET_SECURITY_JWT_SECRET). Spring checks them once at startup.
 *
 * @param jwtSecret    HMAC key for signing tokens; at least 32 characters
 * @param tokenTtl     how long a token stays valid, e.g. 8h (one shift)
 * @param demo         passwords for the three demo accounts; an account is only created when its password is set
 */
@ConfigurationProperties(prefix = "reunitenet.security")
public record SecurityProperties(String jwtSecret, Duration tokenTtl, Demo demo) {

    public record Demo(String adminPassword, String coordinatorPassword, String volunteerPassword) { }

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.length() < 32)
            throw new IllegalStateException("reunitenet.security.jwt-secret (env REUNITENET_SECURITY_JWT_SECRET) "
                    + "must be set to at least 32 characters");
        if (tokenTtl == null) tokenTtl = Duration.ofHours(8);
        if (demo == null) demo = new Demo(null, null, null);
    }
}
