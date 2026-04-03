package com.librario.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record SummaryResponse(
            LocalDate from,
            LocalDate to,
            long totalBooks,
            long totalMembers,
            long activeLoans,
            long overdueLoans,
            long issuedInRange,
            long returnedInRange,
            BigDecimal finesCollectedInRange,
            BigDecimal unpaidFinesTotal,
            BigDecimal totalIncomeAllTime
    ) {
    }

    public record TopBookResponse(
            Long bookId,
            String title,
            String author,
            Long borrows
    ) {
    }

    public record TopBooksResponse(
            LocalDate from,
            LocalDate to,
            List<TopBookResponse> items
    ) {
    }

    public record MonthlyPoint(
            String month,
            long issued,
            long returned,
            BigDecimal finesCollected
    ) {
    }

    public record MonthlySeriesResponse(
            LocalDate from,
            LocalDate to,
            List<MonthlyPoint> items
    ) {
    }
}
