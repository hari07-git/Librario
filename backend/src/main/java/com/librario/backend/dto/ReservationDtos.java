package com.librario.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record CreateReservationRequest(@NotNull Long bookId) {
    }

    public record ReservationResponse(
            Long id,
            Long memberId,
            String memberName,
            Long bookId,
            String bookTitle,
            String status,
            LocalDateTime reservedAt,
            LocalDateTime processedAt,
            LocalDateTime readyAt,
            LocalDateTime expiresAt,
            LocalDateTime fulfilledAt
    ) {
    }
}
