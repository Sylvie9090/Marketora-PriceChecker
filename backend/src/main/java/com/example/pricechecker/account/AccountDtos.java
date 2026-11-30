package com.example.pricechecker.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AccountDtos {
    private AccountDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @Pattern(regexp = "^$|^[0-9]{10}$", message = "Phone number must contain exactly 10 digits.")
            String phoneNumber,
            @NotBlank String password,
            AccountRole role
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank String password
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank String newPassword
    ) {
    }

    public record RoleUpdateRequest(AccountRole role) {
    }

    public record AccountResponse(
            String id,
            String email,
            String phoneNumber,
            AccountRole role,
            AccountStatus status,
            Instant createdAt
    ) {
        public static AccountResponse from(UserAccount account) {
            return new AccountResponse(
                    account.getId(),
                    account.getEmail(),
                    account.getPhoneNumber(),
                    account.getRole(), account.getStatus(),
                    account.getCreatedAt());
        }
    }

    public record StatusUpdateRequest(AccountStatus status) {
    }

    public record AdminPasswordResetRequest(
            @NotBlank @Size(max = 128) String newPassword
    ) {
    }

    public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds,
                               AccountResponse account) {
    }
}
