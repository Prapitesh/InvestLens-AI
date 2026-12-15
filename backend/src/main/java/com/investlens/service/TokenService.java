package com.investlens.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

@Service
public class TokenService {

    private static final Duration LIFETIME = Duration.ofHours(2);
    private static final int MAX_SESSIONS = 1_000;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new HashMap<>();

    public synchronized IssuedToken issue(String username) {
        Instant now = Instant.now();
        sessions.values().removeIf(session -> !now.isBefore(session.expiresAt())
                || session.username().equals(username));
        if (sessions.size() >= MAX_SESSIONS) {
            throw new IllegalStateException("Session limit reached");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiresAt = now.plus(LIFETIME);
        sessions.put(hash(token), new Session(username, expiresAt));
        return new IssuedToken(token, expiresAt);
    }

    public synchronized Optional<String> username(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            return Optional.empty();
        }
        String key = hash(token);
        Session session = sessions.get(key);
        if (session == null || !Instant.now().isBefore(session.expiresAt())) {
            sessions.remove(key);
            return Optional.empty();
        }
        return Optional.of(session.username());
    }

    public synchronized void revoke(String token) {
        if (token != null) {
            sessions.remove(hash(token));
        }
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    public record IssuedToken(String token, Instant expiresAt) {
    }

    private record Session(String username, Instant expiresAt) {
    }
}