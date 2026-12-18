package com.reunitenet.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Which browser origins may call the API ("reunitenet.cors.allowed-origins", env REUNITENET_CORS_ALLOWED_ORIGINS,
 * comma-separated). The React dev server runs on another port than the backend, so the browser treats it as a
 * different site and asks the backend first (a CORS preflight). Defaults to the Vite dev server.
 */
@ConfigurationProperties(prefix = "reunitenet.cors")
public record CorsProperties(List<String> allowedOrigins) {
    public CorsProperties {
        if (allowedOrigins == null || allowedOrigins.isEmpty()) allowedOrigins = List.of("http://localhost:5173");
    }
}
