package com.librario.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class BorrowDtos {

    private BorrowDtos() {
    }

    public record IssueBookRequest(
            @NotNull Long memberId,
            @NotNull Long bookId
    ) {
    }

    public record ReturnBookRequest(
            @NotNull Long borrowRecordId,
            Boolean damaged,
            BigDecimal damageFeeAmount,
            String damageNotes,
            String damagePaymentProvider,
            String damagePaymentReference,
            Boolean collectDamageOffline,
            Boolean collectFineOffline,
            String finePaymentProvider,
            String finePaymentReference
    ) {
    }

    public record RenewBookRequest(
            @NotNull Long borrowRecordId
    ) {
    }

    public record OverduePaymentRequest(
            @NotNull Long borrowRecordId,
            String paymentProvider,
            String paymentReference
    ) {
    }

    public record BorrowRecordResponse(
            Long id,
            Long memberId,
            String memberName,
            Long bookId,
            String bookTitle,
            LocalDate issueDate,
            LocalDate dueDate,
            LocalDate returnDate,
            BigDecimal penalty,
            Boolean finePaid,
            Boolean returned,
            Boolean overdue,
            Integer renewalCount,
            Boolean damageReported,
            BigDecimal damageFee,
            Boolean damageFeePaid,
            String damagePaymentReference
    ) {
    }

    public record OverdueItemResponse(
            Long borrowRecordId,
            Long bookId,
            String bookTitle,
            LocalDate dueDate,
            long daysOverdue,
            BigDecimal totalFine,
            BigDecimal paidAmount,
            BigDecimal outstandingFine,
            Boolean paid,
            String paymentReference,
            LocalDate paidAt
    ) {
    }

    public record BookRequestCreateRequest(@NotNull Long bookId) {
    }

    public record BookRequestResponse(
            Long id,
            Long memberId,
            String memberName,
            Long bookId,
            String bookTitle,
            String status,
            LocalDate requestDate,
            String staffNote
    ) {
    }

    public record DecisionRequest(String note) {
    }

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            String type,
            String linkPath,
            java.time.LocalDateTime createdAt,
            Boolean read
    ) {
    }
}
