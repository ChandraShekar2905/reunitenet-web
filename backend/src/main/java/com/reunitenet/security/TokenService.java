package com.reunitenet.security;

import com.reunitenet.persistence.UserAccountEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/** Issues signed JWTs: who (sub), which role, until when (exp), and the account's token version. */
@Service
public class TokenService {
    private final JwtEncoder encoder;
    private final SecurityProperties props;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, SecurityProperties props, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
    }

    public record IssuedToken(String token, Instant expiresAt) { }

    public IssuedToken issue(UserAccountEntity user) {
        Instant now = clock.instant();
        Instant expires = now.plus(props.tokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("reunitenet")
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(expires)
                .claim("role", user.getRole().name())
                .claim("name", user.getFullName())
                .claim(CurrentAccountValidator.VERSION_CLAIM, user.getTokenVersion())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new IssuedToken(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expires);
    }
}
