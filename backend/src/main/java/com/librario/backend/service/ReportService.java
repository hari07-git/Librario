package com.librario.backend.service;

import com.librario.backend.dto.ReportDtos;
import com.librario.backend.model.PaymentStatus;
import com.librario.backend.repository.BookRepository;
import com.librario.backend.repository.BorrowRecordRepository;
import com.librario.backend.repository.MemberRepository;
import com.librario.backend.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final PaymentRepository paymentRepository;

    public ReportDtos.SummaryResponse summary(LocalDate from, LocalDate to) {
        LocalDate resolvedFrom = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate resolvedTo = to == null ? LocalDate.now() : to;
        if (resolvedFrom.isAfter(resolvedTo)) {
            LocalDate tmp = resolvedFrom;
            resolvedFrom = resolvedTo;
            resolvedTo = tmp;
        }

        long totalBooks = bookRepository.count();
        long totalMembers = memberRepository.count();
        long activeLoans = borrowRecordRepository.countByReturnedFalse();
        long overdueLoans = borrowRecordRepository.countByReturnedFalseAndDueDateBefore(LocalDate.now());
        BigDecimal totalIncomeAllTime = paymentRepository.sumAmountByStatus(PaymentStatus.PAID);

        return new ReportDtos.SummaryResponse(
                resolvedFrom,
                resolvedTo,
                totalBooks,
                totalMembers,
                activeLoans,
                overdueLoans,
                borrowRecordRepository.countIssuedBetween(resolvedFrom, resolvedTo),
                borrowRecordRepository.countReturnedBetween(resolvedFrom, resolvedTo),
                borrowRecordRepository.sumPaidFinesBetween(resolvedFrom, resolvedTo),
                borrowRecordRepository.sumUnpaidFines(),
                totalIncomeAllTime
        );
    }

    public ReportDtos.TopBooksResponse topBooks(LocalDate from, LocalDate to, int limit) {
        LocalDate resolvedFrom = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate resolvedTo = to == null ? LocalDate.now() : to;
        int resolvedLimit = Math.max(1, Math.min(limit <= 0 ? 10 : limit, 50));

        List<ReportDtos.TopBookResponse> items = borrowRecordRepository.topBorrowedBooks(resolvedFrom, resolvedTo).stream()
                .limit(resolvedLimit)
                .map(row -> new ReportDtos.TopBookResponse(row.getBookId(), row.getTitle(), row.getAuthor(), row.getBorrows()))
                .toList();

        return new ReportDtos.TopBooksResponse(resolvedFrom, resolvedTo, items);
    }

    public ReportDtos.MonthlySeriesResponse monthlySeries(LocalDate from, LocalDate to) {
        LocalDate baseTo = to == null ? LocalDate.now() : to;
        LocalDate baseFrom = from == null ? baseTo.minusMonths(6).withDayOfMonth(1) : from;
        // Keep lambda-captured values effectively final.
        final LocalDate resolvedFrom = baseFrom.isAfter(baseTo) ? baseTo : baseFrom;
        final LocalDate resolvedTo = baseFrom.isAfter(baseTo) ? baseFrom : baseTo;

        YearMonth start = YearMonth.from(resolvedFrom);
        YearMonth end = YearMonth.from(resolvedTo);
        int months = (end.getYear() - start.getYear()) * 12 + (end.getMonthValue() - start.getMonthValue());
        months = Math.max(0, Math.min(months, 24));

        final LocalDate rangeFrom = resolvedFrom;
        final LocalDate rangeTo = resolvedTo;
        List<ReportDtos.MonthlyPoint> points = java.util.stream.IntStream.rangeClosed(0, months)
                .mapToObj(i -> start.plusMonths(i))
                .map(ym -> {
                    LocalDate monthStart = ym.atDay(1);
                    LocalDate monthEnd = ym.atEndOfMonth();
                    LocalDate clippedStart = monthStart.isBefore(rangeFrom) ? rangeFrom : monthStart;
                    LocalDate clippedEnd = monthEnd.isAfter(rangeTo) ? rangeTo : monthEnd;
                    long issued = borrowRecordRepository.countIssuedBetween(clippedStart, clippedEnd);
                    long returned = borrowRecordRepository.countReturnedBetween(clippedStart, clippedEnd);
                    BigDecimal fines = borrowRecordRepository.sumPaidFinesBetween(clippedStart, clippedEnd);
                    return new ReportDtos.MonthlyPoint(ym.toString(), issued, returned, fines);
                })
                .toList();

        return new ReportDtos.MonthlySeriesResponse(resolvedFrom, resolvedTo, points);
    }
}
