package com.smartassess.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.smartassess.auth.domain.AccountStatus;
import com.smartassess.auth.domain.Role;

import java.util.Set;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(@NotBlank @Size(max=150) String fullName,
                                  @Email @NotBlank String email,
                                  @Size(min=10, max=128) String password) {}

    public record LoginRequest(@Email @NotBlank String email,
                               @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record StatusRequest(@NotNull AccountStatus status) {}

    public record UpdateProfileRequest(@NotBlank @Size(max=150) String fullName) {}

    public record AuthResponse(String accessToken, String refreshToken, long expiresInSeconds, UserResponse user) {}

    public record UserResponse(UUID id, String fullName, String email, AccountStatus accountStatus,
                               boolean enabled, Set<Role> roles) {}
}
