package com.rahim.agentgpt.auth.service;

import com.rahim.agentgpt.auth.dto.AuthResponse;
import com.rahim.agentgpt.auth.dto.LoginRequest;
import com.rahim.agentgpt.auth.dto.RegisterRequest;
import com.rahim.agentgpt.auth.entity.RevokedToken;
import com.rahim.agentgpt.auth.exception.DuplicateEmailException;
import com.rahim.agentgpt.auth.exception.InvalidCredentialsException;
import com.rahim.agentgpt.auth.repository.RevokedTokenRepository;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.common.security.JwtService;
import com.rahim.agentgpt.user.dto.UserResponse;
import com.rahim.agentgpt.user.entity.Role;
import com.rahim.agentgpt.user.entity.User;
import com.rahim.agentgpt.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUserProvider currentUserProvider;

    public AuthService(
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            CurrentUserProvider currentUserProvider
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        User user = new User(
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                Role.USER
        );
        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return AuthResponse.bearer(token, UserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user);
        return AuthResponse.bearer(token, UserResponse.from(user));
    }

    @Transactional
    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return;
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            return;
        }
        try {
            Instant expiresAt = jwtService.extractExpiration(token);
            String tokenHash = jwtService.hashToken(token);
            if (!revokedTokenRepository.existsByTokenHash(tokenHash)) {
                revokedTokenRepository.save(new RevokedToken(tokenHash, expiresAt));
            }
            revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
        } catch (JwtException ignored) {
            // Token is already invalid/expired.
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        return UserResponse.from(currentUserProvider.getCurrentUser());
    }
}
