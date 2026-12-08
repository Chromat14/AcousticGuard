package com.project.acousticguard.auth.service;

import com.project.acousticguard.auth.dto.AuthResponse;
import com.project.acousticguard.auth.dto.LoginRequest;
import com.project.acousticguard.auth.dto.RegisterRequest;
import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.auth.entity.Role;
import com.project.acousticguard.auth.repository.AppUserRepository;
import com.project.acousticguard.auth.security.JwtService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest req) {
        validatePasswordByteLength(req.password());
        String normalizedEmail = req.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email is already registered.");
        }

        try {
            AppUser user = userRepository.save(new AppUser(
                    normalizedEmail,
                    passwordEncoder.encode(req.password()),
                    req.name(),
                    Role.MEMBER
            ));
            String token = jwtService.generateToken(user);
            return new AuthResponse(token, user.getEmail(), user.getArtistOrLabelName(), user.getRole().name());
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("An account with this email is already registered.");
        }
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();

        AppUser user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!user.isActive() || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getEmail(), user.getArtistOrLabelName(), user.getRole().name());
    }

    private void validatePasswordByteLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password exceeds maximum allowed byte length (72 bytes).");
        }
    }
}
