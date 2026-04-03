package com.librario.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class MemberDtos {

    private MemberDtos() {
    }

    public record MembershipPlanRequest(
            @NotBlank String name,
            @NotNull Integer durationInDays,
            @NotNull Integer maxBorrowDays,
            @NotNull Integer maxActiveBorrows,
            @NotNull BigDecimal fee
    ) {
    }

    public record MembershipPlanResponse(
            Long id,
            String name,
            Integer durationInDays,
            Integer maxBorrowDays,
            Integer maxActiveBorrows,
            BigDecimal fee
    ) {
    }

    public record MembershipPurchaseRequest(@NotNull Long membershipPlanId) {
    }

    public record MembershipPurchaseResponse(
            Long id,
            Long userId,
            String userName,
            Long membershipPlanId,
            String membershipPlanName,
            BigDecimal amount,
            String paymentProvider,
            String paymentReference,
            String status,
            LocalDateTime requestedAt,
            LocalDateTime processedAt,
            String adminNote
    ) {
    }

    public record DecisionRequest(String note) {
    }

    public record MembershipOverviewResponse(
            MemberResponse activeMembership,
            MembershipPurchaseResponse latestPurchaseRequest
    ) {
    }

    public record MemberRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String phone,
            LocalDate joinDate,
            Long membershipPlanId,
            Boolean active
    ) {
    }

    public record MemberResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            LocalDate joinDate,
            LocalDate expiryDate,
            Boolean active,
            MembershipPlanResponse membershipPlan
    ) {
    }
}
