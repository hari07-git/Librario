package com.librario.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 64) String password,
            String phone,
            String avatarUrl,
            String bio,
            Set<String> roles
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record JwtResponse(
            String token,
            Long userId,
            String fullName,
            String email,
            String phone,
            String bio,
            String avatarUrl,
            Set<String> roles
    ) {
    }

    public record OtpVerificationRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 4, max = 8) String otp
    ) {
    }

    public record CreateLibrarianRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 64) String password,
            String phone,
            String avatarUrl,
            String bio
    ) {
    }

    public record ProfileResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String bio,
            String avatarUrl,
            Boolean emailVerified,
            Boolean approvalPending,
            Set<String> roles
    ) {
    }

    public record ProfileUpdateRequest(
            @NotBlank String fullName,
            String phone,
            String bio,
            String avatarUrl
    ) {
    }

    public record ApprovalRequest(Long membershipPlanId) {
    }

    public record PasswordResetRequest(@NotBlank @Email String email) {
    }

    public record PasswordResetConfirmRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 64) String newPassword
    ) {
    }

    public record PasswordChangeRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 64) String newPassword
    ) {
    }

    public record DeleteAccountRequest(
            @NotBlank String currentPassword,
            @NotBlank String confirm
    ) {
    }
}
