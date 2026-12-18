package com.reunitenet.security;

import com.reunitenet.persistence.UserAccountEntity;
import com.reunitenet.persistence.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

/** Sign-in with lockout, as in the legacy AuthService. */
@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;
    private final TokenService tokens;
    private final Clock clock;

    public AuthService(AuthenticationManager authenticationManager, UserAccountRepository users,
                       TokenService tokens, Clock clock) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.tokens = tokens;
        this.clock = clock;
    }

    public record LoginResult(TokenService.IssuedToken token, UserAccountEntity user) { }

    /**
     * Signs in. If a role is given (the sign-in screen's role tab), the account must have that role; a wrong
     * role is answered exactly like a wrong password and counts as a failed attempt, so the response never
     * reveals that a password was right or which role an account has.
     * noRollbackFor: the failed-attempt counter must be saved even though we end by throwing.
     */
    @Transactional(noRollbackFor = AuthenticationException.class)
    public LoginResult login(String username, String password, Role role) {
        String name = username.trim().toLowerCase(Locale.ROOT);
        try {
            authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(name, password));
        } catch (BadCredentialsException e) {
            users.findById(name).ifPresent(UserAccountEntity::recordFailure);
            throw e;
        }
        UserAccountEntity user = users.findById(name).orElseThrow();
        if (role != null && user.getRole() != role) {
            user.recordFailure();
            throw new BadCredentialsException("Bad credentials");
        }
        user.recordSuccess(clock.instant());
        return new LoginResult(tokens.issue(user), user);
    }
}
