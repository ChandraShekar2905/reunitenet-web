package com.reunitenet.web;

import com.reunitenet.security.Role;
import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/auth/login. role is optional: the sign-in screen's role tab. */
public record LoginRequest(@NotBlank String username, @NotBlank String password, Role role) { }
