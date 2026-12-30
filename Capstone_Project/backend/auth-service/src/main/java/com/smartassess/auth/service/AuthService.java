package com.smartassess.auth.service;

import com.smartassess.auth.domain.AccountStatus;
import com.smartassess.auth.domain.RefreshToken;
import com.smartassess.auth.domain.Role;
import com.smartassess.auth.domain.User;
import com.smartassess.auth.dto.AuthDtos;
import com.smartassess.auth.repository.RefreshTokenRepository;
import com.smartassess.auth.repository.UserRepository;
import com.smartassess.auth.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService implements UserDetailsService {
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshTokenDays;
    private final long accessTokenMinutes;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.security.refresh-token-days:14}") long refreshTokenDays,
                       @Value("${app.security.access-token-minutes:15}") long accessTokenMinutes) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenDays = refreshTokenDays;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    @Transactional
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) throw new IllegalArgumentException("An account already exists for this email");
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAccountStatus(AccountStatus.PENDING);
        user.setRoles(Set.of(Role.STUDENT));
        return toUserResponse(users.save(user));
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        if (!user.isEnabled() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String hash = jwtService.hashToken(request.refreshToken());
        RefreshToken stored = refreshTokens.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token is invalid"));
        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Refresh token is invalid or expired");
        }
        User user = stored.getUser();
        if (!user.isEnabled() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }
        String replacement = jwtService.generateRefreshToken();
        RefreshToken newToken = persistRefreshToken(user, replacement);
        stored.setRevoked(true);
        stored.setReplacedBy(newToken.getId());
        refreshTokens.save(stored);
        return issueTokens(user, replacement);
    }

    @Transactional
    public void logout(String refreshToken) {
        String hash = jwtService.hashToken(refreshToken);
        refreshTokens.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokens.save(token);
        });
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getProfile(String email) {
        return users.findByEmail(normalize(email))
                .map(this::toUserResponse)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    @Transactional
    public AuthDtos.UserResponse updateProfile(String email, AuthDtos.UpdateProfileRequest request) {
        User user = users.findByEmail(normalize(email)).orElseThrow(() -> new UsernameNotFoundException("User not found"));
        user.setFullName(request.fullName().trim());
        return toUserResponse(users.save(user));
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.UserResponse> listUsers() {
        return users.findAll().stream().map(this::toUserResponse).toList();
    }

    @Transactional
    public AuthDtos.UserResponse updateStatus(UUID userId, AccountStatus status) {
        User user = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setAccountStatus(status);
        return toUserResponse(users.save(user));
    }

    @Transactional
    public AuthDtos.UserResponse updateRoles(UUID userId, Set<Role> roles) {
        if (roles == null || roles.isEmpty()) throw new IllegalArgumentException("At least one role is required");
        User user = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setRoles(roles);
        return toUserResponse(users.save(user));
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = users.findByEmail(normalize(email)).orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .disabled(!user.isEnabled() || user.getAccountStatus() != AccountStatus.ACTIVE)
                .authorities(user.getRoles().stream().map(role -> "ROLE_" + role.name()).toArray(String[]::new))
                .build();
    }

    private AuthDtos.AuthResponse issueTokens(User user) {
        String refreshToken = jwtService.generateRefreshToken();
        persistRefreshToken(user, refreshToken);
        return issueTokens(user, refreshToken);
    }

    private AuthDtos.AuthResponse issueTokens(User user, String refreshToken) {
        Set<String> roles = user.getRoles().stream().map(Role::name).collect(Collectors.toSet());
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), roles);
        return new AuthDtos.AuthResponse(accessToken, refreshToken, accessTokenMinutes * 60L, toUserResponse(user));
    }

    private RefreshToken persistRefreshToken(User user, String rawToken) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(jwtService.hashToken(rawToken));
        token.setExpiresAt(Instant.now().plusSeconds(refreshTokenDays * 86400));
        token.setRevoked(false);
        return refreshTokens.save(token);
    }

    private AuthDtos.UserResponse toUserResponse(User user) {
        return new AuthDtos.UserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getAccountStatus(), user.isEnabled(), Set.copyOf(user.getRoles()));
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
