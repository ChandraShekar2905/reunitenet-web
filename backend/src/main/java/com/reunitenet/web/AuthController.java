package com.reunitenet.web;

import com.reunitenet.security.AuthService;
import com.reunitenet.security.Role;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    public record LoginResponse(String token, String tokenType, Instant expiresAt, UserView user) { }

    /** Public. Returns a JWT to send as "Authorization: Bearer <token>" on every other /api call. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        var result = auth.login(r.username(), r.password(), r.role());
        var u = result.user();
        return new LoginResponse(result.token().token(), "Bearer", result.token().expiresAt(),
                UserView.of(u.getUsername(), u.getFullName(), u.getRole()));
    }

    /** Who the token belongs to; read straight from the validated token, no database call. */
    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        return UserView.of(jwt.getSubject(), jwt.getClaimAsString("name"), Role.valueOf(jwt.getClaimAsString("role")));
    }
}
