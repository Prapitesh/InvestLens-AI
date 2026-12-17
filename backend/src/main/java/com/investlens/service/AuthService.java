package com.investlens.service;

import com.investlens.dto.AuthRequest;
import com.investlens.dto.AuthResponse;
import com.investlens.entity.UserAccount;
import com.investlens.repository.UserAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserAccountRepository repository;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthService(UserAccountRepository repository, PasswordEncoder encoder, TokenService tokens) {
        this.repository = repository;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode("nonexistent-account-placeholder");
    }

    public AuthResponse register(AuthRequest request) {
        validatePassword(request.password());
        String username = normalize(request.username());
        if (DemoService.USERNAME.equals(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reserved demo username");
        }
        try {
            repository.saveAndFlush(new UserAccount(username, encoder.encode(request.password())));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
        }
        return issue(username);
    }

    public AuthResponse login(AuthRequest request) {
        validatePassword(request.password());
        String username = normalize(request.username());
        UserAccount user = repository.findByUsername(username).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = encoder.matches(request.password(), hash);
        if (user == null || !matches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return issue(user.getUsername());
    }

    private AuthResponse issue(String username) {
        TokenService.IssuedToken token = tokens.issue(username);
        return new AuthResponse(username, token.token(), token.expiresAt());
    }

    private String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    private void validatePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
    }
}