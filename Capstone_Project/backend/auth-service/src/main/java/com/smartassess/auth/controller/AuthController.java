package com.smartassess.auth.controller;

import com.smartassess.auth.domain.AccountStatus;
import com.smartassess.auth.domain.Role;
import com.smartassess.auth.dto.AuthDtos;
import com.smartassess.auth.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthDtos.UserResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/auth/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/auth/refresh")
    public AuthDtos.AuthResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/me")
    public AuthDtos.UserResponse me(Authentication authentication) {
        return authService.getProfile(authentication.getName());
    }

    @PutMapping("/users/me")
    public AuthDtos.UserResponse updateProfile(Authentication authentication,
                                               @Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        return authService.updateProfile(authentication.getName(), request);
    }

    @GetMapping("/users/directory")
    public List<AuthDtos.UserResponse> directory() {
        return authService.listUsers();
    }

    @GetMapping("/admin/users")
    public List<AuthDtos.UserResponse> listUsers() {
        return authService.listUsers();
    }

    @GetMapping("/admin/stats")
    public java.util.Map<String, Long> adminStats() {
        List<AuthDtos.UserResponse> all = authService.listUsers();
        long students = all.stream().filter(u -> u.roles().contains(Role.STUDENT)).count();
        long faculty = all.stream().filter(u -> u.roles().contains(Role.FACULTY)).count();
        long admins = all.stream().filter(u -> u.roles().contains(Role.ADMIN)).count();
        long active = all.stream().filter(u -> u.accountStatus() == AccountStatus.ACTIVE).count();
        long pending = all.stream().filter(u -> u.accountStatus() == AccountStatus.PENDING).count();
        long suspended = all.stream().filter(u -> u.accountStatus() == AccountStatus.SUSPENDED).count();
        return java.util.Map.of(
                "totalUsers", (long) all.size(),
                "students", students,
                "faculty", faculty,
                "admins", admins,
                "active", active,
                "pending", pending,
                "suspended", suspended);
    }

    @PatchMapping("/admin/users/{id}/status")
    public AuthDtos.UserResponse updateStatus(@PathVariable UUID id,
                                               @Valid @RequestBody AuthDtos.StatusRequest request) {
        return authService.updateStatus(id, request.status());
    }

    @PutMapping("/admin/users/{id}/roles")
    public AuthDtos.UserResponse updateRoles(@PathVariable UUID id,
                                              @Valid @Size(min = 1) @RequestBody Set<Role> roles) {
        return authService.updateRoles(id, roles);
    }
}
