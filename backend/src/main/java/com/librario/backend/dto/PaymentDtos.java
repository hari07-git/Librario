package com.librario.backend.dto;

import com.librario.backend.model.PaymentStatus;
import com.librario.backend.model.PaymentType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record PaymentResponse(
            Long id,
            PaymentType type,
            BigDecimal amount,
            String provider,
            String reference,
            PaymentStatus status,
            LocalDateTime createdAt,
            LocalDateTime paidAt,
            Long borrowRecordId,
            String bookTitle,
            Long membershipPurchaseId,
            String membershipPlanName
    ) {
    }
}

