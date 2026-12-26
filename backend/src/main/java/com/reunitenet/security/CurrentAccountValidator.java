package com.reunitenet.security;

import com.reunitenet.persistence.UserAccountRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Checks on every request that the token's account may still use it. A signature only proves that we issued the token;
 * without this, a disabled user would keep access until it expires. The price is one lookup by primary key per request.
 */
@Component
public class CurrentAccountValidator implements OAuth2TokenValidator<Jwt> {
    static final String VERSION_CLAIM = "ver";

    private static final OAuth2Error ENDED =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "This session has ended. Sign in again.", null);

    private final UserAccountRepository users;

    public CurrentAccountValidator(UserAccountRepository users) { this.users = users; }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        // Tokens from before versions existed carry none; every account started at 0.
        long version = token.getClaim(VERSION_CLAIM) instanceof Number n ? n.longValue() : 0;
        boolean current = users.findById(token.getSubject())
                .filter(u -> u.isActive() && u.getTokenVersion() == version)
                .isPresent();
        return current ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(ENDED);
    }
}
