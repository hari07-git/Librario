package com.librario.backend.service;

import com.librario.backend.dto.BorrowDtos;
import com.librario.backend.exception.BadRequestException;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.Book;
import com.librario.backend.model.BookRequestStatus;
import com.librario.backend.model.BorrowRecord;
import com.librario.backend.model.Member;
import com.librario.backend.model.User;
import com.librario.backend.repository.BookRequestRepository;
import com.librario.backend.repository.BorrowRecordRepository;
import com.librario.backend.repository.UserRepository;
import com.librario.backend.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BorrowService {

    private final BorrowRecordRepository borrowRecordRepository;
    private final MembershipService membershipService;
    private final BookService bookService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final BookRequestRepository bookRequestRepository;
    private final PaymentService paymentService;
    private final UserRepository userRepository;

    @Value("${app.library.fine-per-day}")
    private BigDecimal finePerDay;

    @Value("${app.library.default-borrow-days}")
    private Integer defaultBorrowDays;

    @Value("${app.library.damage-fee}")
    private BigDecimal damageFee;

    @Transactional
    public BorrowDtos.BorrowRecordResponse issueBook(BorrowDtos.IssueBookRequest request) {
        Member member = membershipService.getMemberEntity(request.memberId());
        Book book = bookService.findBook(request.bookId());

        if (!member.getActive() || member.getExpiryDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Member is inactive or membership has expired.");
        }
        if (member.getMembershipPlan() != null && member.getMembershipPlan().getMaxActiveBorrows() != null) {
            long activeCount = borrowRecordRepository.countByMemberIdAndReturnedFalse(member.getId());
            int limit = Math.max(1, member.getMembershipPlan().getMaxActiveBorrows());
            if (activeCount >= limit) {
                throw new BadRequestException("Borrowing limit reached for this membership plan (" + limit + " active books).");
            }
        }
        if (Boolean.TRUE.equals(book.getDamaged())) {
            throw new BadRequestException("Damaged books cannot be issued.");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new BadRequestException("Book is currently unavailable.");
        }

        LocalDate issueDate = LocalDate.now();
        int maxBorrowDays = member.getMembershipPlan() != null
                ? member.getMembershipPlan().getMaxBorrowDays()
                : defaultBorrowDays;

        book.setAvailableCopies(book.getAvailableCopies() - 1);

        BorrowRecord record = borrowRecordRepository.save(BorrowRecord.builder()
                .book(book)
                .member(member)
                .issueDate(issueDate)
                .dueDate(issueDate.plusDays(maxBorrowDays))
                .penalty(BigDecimal.ZERO)
                .returned(false)
                .build());

        notificationService.createNotification(
                member.getEmail(),
                "Book issued",
                "Book issued: " + book.getTitle() + ", due on " + record.getDueDate(),
                "CIRCULATION",
                "/app/my-books"
        );
        emailService.sendBookIssuedEmail(member.getEmail(), member.getFullName(), book.getTitle(), record.getDueDate(), finePerDay);
        return toResponse(record);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse returnBook(BorrowDtos.ReturnBookRequest request) {
        BorrowRecord record = borrowRecordRepository.findDetailedById(request.borrowRecordId())
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        return completeReturn(record, request);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse myReturnBook(BorrowDtos.ReturnBookRequest request) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        BorrowRecord record = borrowRecordRepository.findDetailedById(request.borrowRecordId())
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!record.getMember().getId().equals(member.getId())) {
            throw new BadRequestException("You can return only your own borrowed books.");
        }
        return completeReturn(record, request);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse renewBook(BorrowDtos.RenewBookRequest request) {
        BorrowRecord record = borrowRecordRepository.findDetailedById(request.borrowRecordId())
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        return completeRenewal(record);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse myRenewBook(BorrowDtos.RenewBookRequest request) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        BorrowRecord record = borrowRecordRepository.findDetailedById(request.borrowRecordId())
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!record.getMember().getId().equals(member.getId())) {
            throw new BadRequestException("You can renew only your own borrowed books.");
        }
        return completeRenewal(record);
    }

    private BorrowDtos.BorrowRecordResponse completeReturn(BorrowRecord record, BorrowDtos.ReturnBookRequest request) {
        if (record.getReturned()) {
            throw new BadRequestException("Book has already been returned.");
        }

        boolean reportedDamaged = Boolean.TRUE.equals(request.damaged());
        BigDecimal requestedDamageFee = request.damageFeeAmount();
        if (requestedDamageFee != null && requestedDamageFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Damage fee amount cannot be negative.");
        }
        BigDecimal appliedDamageFee = reportedDamaged
                ? (requestedDamageFee != null ? requestedDamageFee : damageFee)
                : BigDecimal.ZERO;
        boolean collectDamageOffline = Boolean.TRUE.equals(request.collectDamageOffline());
        boolean collectFineOffline = Boolean.TRUE.equals(request.collectFineOffline());

        if (reportedDamaged && appliedDamageFee.compareTo(BigDecimal.ZERO) > 0) {
            String ref = request.damagePaymentReference();
            if (ref == null || ref.isBlank()) {
                if (!collectDamageOffline) {
                    throw new BadRequestException("Damage fee payment is required before returning a damaged book.");
                }
            }
        }

        LocalDate returnDate = LocalDate.now();
        record.setReturnDate(returnDate);
        record.setReturned(true);
        BigDecimal overduePenaltyTotal = calculatePenalty(record.getDueDate(), returnDate);
        BigDecimal overduePenalty = overduePenaltyTotal.subtract(overduePaidAmount(record, returnDate)).max(BigDecimal.ZERO);
        record.setDamageReported(reportedDamaged);
        record.setDamageNotes(reportedDamaged ? (request.damageNotes() == null ? "" : request.damageNotes().trim()) : null);
        record.setDamageFee(appliedDamageFee);
        record.setPenalty(overduePenalty.add(appliedDamageFee));

        if (reportedDamaged) {
            // Damaged books are restricted from circulation until staff restores them.
            record.getBook().setDamaged(true);
            record.setDamageFeePaid(true);
            record.setDamageFeePaidAt(returnDate);
            String resolvedDamageProvider = (request.damagePaymentProvider() == null || request.damagePaymentProvider().isBlank())
                    ? (collectDamageOffline ? "Offline Cash" : "Razorpay Demo")
                    : request.damagePaymentProvider().trim();
            String resolvedDamageReference = (request.damagePaymentReference() == null || request.damagePaymentReference().isBlank())
                    ? (collectDamageOffline ? "CASH-DMG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() : null)
                    : request.damagePaymentReference().trim();
            if (appliedDamageFee.compareTo(BigDecimal.ZERO) > 0 && (resolvedDamageReference == null || resolvedDamageReference.isBlank())) {
                throw new BadRequestException("Damage fee payment reference is required before returning a damaged book.");
            }
            record.setDamagePaymentProvider(resolvedDamageProvider);
            record.setDamagePaymentReference(resolvedDamageReference);

            if (appliedDamageFee.compareTo(BigDecimal.ZERO) > 0) {
                paymentService.recordDamageFeePayment(
                        resolvePaymentUser(record.getMember()),
                        record.getMember(),
                        record,
                        appliedDamageFee,
                        record.getDamagePaymentProvider(),
                        record.getDamagePaymentReference()
                );
            }
        } else {
            record.setDamageFeePaid(false);
            record.setDamageFeePaidAt(null);
            record.setDamagePaymentProvider(null);
            record.setDamagePaymentReference(null);
        }

        if (record.getPenalty() != null && record.getPenalty().compareTo(BigDecimal.ZERO) > 0) {
            record.setFinePaid(false);
            record.setFinePaidAt(null);
        } else {
            record.setFinePaid(true);
            record.setFinePaidAt(returnDate);
        }

        // If the only penalty is the damage fee and it was paid via the demo flow, mark the total penalty as paid.
        if (record.getPenalty() != null
                && record.getPenalty().compareTo(BigDecimal.ZERO) > 0
                && overduePenalty.compareTo(BigDecimal.ZERO) == 0
                && record.getDamageFeePaid()) {
            record.setFinePaid(true);
            record.setFinePaidAt(returnDate);
        }

        if (collectFineOffline && overduePenalty.compareTo(BigDecimal.ZERO) > 0) {
            String resolvedProvider = (request.finePaymentProvider() == null || request.finePaymentProvider().isBlank())
                    ? "Offline Cash"
                    : request.finePaymentProvider().trim();
            String resolvedReference = (request.finePaymentReference() == null || request.finePaymentReference().isBlank())
                    ? "CASH-FINE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                    : request.finePaymentReference().trim();

            record.setFinePaid(true);
            record.setFinePaidAt(returnDate);
            record.setOverduePaymentProvider(resolvedProvider);
            record.setOverduePaymentReference(resolvedReference);

            paymentService.recordOverduePayment(
                    resolvePaymentUser(record.getMember()),
                    record.getMember(),
                    record,
                    overduePenalty,
                    resolvedProvider,
                    resolvedReference
            );
        }
        record.getBook().setAvailableCopies(record.getBook().getAvailableCopies() + 1);

        notificationService.createNotification(
                record.getMember().getEmail(),
                "Book returned",
                "Book returned: " + record.getBook().getTitle() + ", penalty: " + record.getPenalty(),
                "CIRCULATION",
                "/app/my-books"
        );
        emailService.sendBookReturnedEmail(
                record.getMember().getEmail(),
                record.getMember().getFullName(),
                record.getBook().getTitle(),
                returnDate,
                record.getPenalty(),
                record.getDamageReported(),
                record.getDamageFee()
        );
        return toResponse(record);
    }

    public List<BorrowDtos.OverdueItemResponse> myOverdues() {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        LocalDate today = LocalDate.now();
        return borrowRecordRepository.findByMemberIdAndReturnedFalseAndDueDateBefore(member.getId(), today).stream()
                .map(record -> toOverdueItem(record, today))
                .toList();
    }

    @Transactional
    public BorrowDtos.OverdueItemResponse payMyOverdueDemo(BorrowDtos.OverduePaymentRequest request) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        BorrowRecord record = borrowRecordRepository.findDetailedById(request.borrowRecordId())
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!Objects.equals(record.getMember().getId(), member.getId())) {
            throw new BadRequestException("You can pay fines only for your own borrowed books.");
        }
        if (record.getReturned()) {
            throw new BadRequestException("Overdue fine payment is available only for active borrowings.");
        }
        LocalDate today = LocalDate.now();
        if (!record.getDueDate().isBefore(today)) {
            throw new BadRequestException("This borrowing is not overdue yet.");
        }

        BigDecimal totalFineToday = calculatePenalty(record.getDueDate(), today);
        if (totalFineToday.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("No overdue fine is due for this borrowing.");
        }

        String reference = request.paymentReference();
        if (reference == null || reference.isBlank()) {
            throw new BadRequestException("Payment reference is required.");
        }

        record.setOverduePaymentProvider(request.paymentProvider() == null || request.paymentProvider().isBlank()
                ? "Razorpay Demo"
                : request.paymentProvider().trim());
        record.setOverduePaymentReference(reference.trim());
        record.setOverduePaidAt(today);
        record.setOverduePaidAmount(totalFineToday);

        paymentService.recordOverduePayment(
                member.getUser(),
                member,
                record,
                totalFineToday,
                record.getOverduePaymentProvider(),
                record.getOverduePaymentReference()
        );

        notificationService.createNotification(
                record.getMember().getEmail(),
                "Overdue fine paid",
                "Payment recorded for \"" + record.getBook().getTitle() + "\". Reference: " + record.getOverduePaymentReference(),
                "PAYMENT",
                "/app/overdues"
        );
        emailService.sendOverduePaymentReceivedEmail(
                record.getMember().getEmail(),
                record.getMember().getFullName(),
                record.getBook().getTitle(),
                totalFineToday,
                record.getOverduePaymentReference()
        );

        return toOverdueItem(record, today);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse markFinePaid(Long borrowRecordId, boolean paid) {
        BorrowRecord record = borrowRecordRepository.findDetailedById(borrowRecordId)
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!record.getReturned()) {
            throw new BadRequestException("Fine payment can be tracked only after return.");
        }
        if (record.getPenalty() == null || record.getPenalty().compareTo(BigDecimal.ZERO) <= 0) {
            record.setFinePaid(true);
            record.setFinePaidAt(LocalDate.now());
            return toResponse(record);
        }
        record.setFinePaid(paid);
        record.setFinePaidAt(paid ? LocalDate.now() : null);
        notificationService.createNotification(
                record.getMember().getEmail(),
                paid ? "Fine marked paid" : "Fine marked unpaid",
                "Fine status updated for: " + record.getBook().getTitle() + "."
        );
        return toResponse(record);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse collectOfflineFine(Long borrowRecordId, String provider, String reference) {
        BorrowRecord record = borrowRecordRepository.findDetailedById(borrowRecordId)
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!record.getReturned()) {
            throw new BadRequestException("Offline fine collection is available only after return.");
        }

        BigDecimal penalty = record.getPenalty() == null ? BigDecimal.ZERO : record.getPenalty();
        if (penalty.compareTo(BigDecimal.ZERO) <= 0) {
            record.setFinePaid(true);
            record.setFinePaidAt(LocalDate.now());
            return toResponse(record);
        }

        BigDecimal damageAlreadyPaid = Boolean.TRUE.equals(record.getDamageFeePaid()) && record.getDamageFee() != null
                ? record.getDamageFee()
                : BigDecimal.ZERO;
        BigDecimal prepaidOverdue = record.getOverduePaidAmount() == null ? BigDecimal.ZERO : record.getOverduePaidAmount();

        BigDecimal fineOutstanding = penalty.subtract(damageAlreadyPaid).subtract(prepaidOverdue);
        if (fineOutstanding.compareTo(BigDecimal.ZERO) < 0) {
            fineOutstanding = BigDecimal.ZERO;
        }

        String resolvedProvider = (provider == null || provider.isBlank()) ? "Offline Cash" : provider.trim();
        String resolvedReference = (reference == null || reference.isBlank())
                ? "CASH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : reference.trim();

        record.setFinePaid(true);
        record.setFinePaidAt(LocalDate.now());
        record.setOverduePaymentProvider(resolvedProvider);
        record.setOverduePaymentReference(resolvedReference);

        if (fineOutstanding.compareTo(BigDecimal.ZERO) > 0) {
            paymentService.recordOverduePayment(
                    resolvePaymentUser(record.getMember()),
                    record.getMember(),
                    record,
                    fineOutstanding,
                    resolvedProvider,
                    resolvedReference
            );
        }

        notificationService.createNotification(
                record.getMember().getEmail(),
                "Offline fine collected",
                "Offline fine collected for: " + record.getBook().getTitle() + ". Reference: " + resolvedReference,
                "PAYMENT",
                "/app/payments"
        );

        return toResponse(record);
    }

    @Transactional
    public BorrowDtos.BorrowRecordResponse collectOfflineDamageFee(Long borrowRecordId, String provider, String reference) {
        BorrowRecord record = borrowRecordRepository.findDetailedById(borrowRecordId)
                .orElseThrow(() -> new NotFoundException("Borrow record not found"));
        if (!record.getReturned()) {
            throw new BadRequestException("Offline damage fee collection is available only after return.");
        }
        if (!Boolean.TRUE.equals(record.getDamageReported()) || record.getDamageFee() == null || record.getDamageFee().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("No damage fee is due for this borrowing.");
        }
        if (Boolean.TRUE.equals(record.getDamageFeePaid())) {
            return toResponse(record);
        }

        String resolvedProvider = (provider == null || provider.isBlank()) ? "Offline Cash" : provider.trim();
        String resolvedReference = (reference == null || reference.isBlank())
                ? "CASH-DMG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : reference.trim();

        record.setDamageFeePaid(true);
        record.setDamageFeePaidAt(LocalDate.now());
        record.setDamagePaymentProvider(resolvedProvider);
        record.setDamagePaymentReference(resolvedReference);

        paymentService.recordDamageFeePayment(
                resolvePaymentUser(record.getMember()),
                record.getMember(),
                record,
                record.getDamageFee(),
                resolvedProvider,
                resolvedReference
        );

        // If damage fee is the only component, mark the record fully settled.
        BigDecimal totalPenalty = record.getPenalty() == null ? BigDecimal.ZERO : record.getPenalty();
        BigDecimal remainingFine = totalPenalty.subtract(record.getDamageFee());
        if (remainingFine.compareTo(BigDecimal.ZERO) <= 0) {
            record.setFinePaid(true);
            record.setFinePaidAt(LocalDate.now());
        }

        notificationService.createNotification(
                record.getMember().getEmail(),
                "Offline damage fee collected",
                "Offline damage fee collected for: " + record.getBook().getTitle() + ". Reference: " + resolvedReference,
                "PAYMENT",
                "/app/payments"
        );

        return toResponse(record);
    }

    private User resolvePaymentUser(Member member) {
        if (member != null && member.getUser() != null) {
            return member.getUser();
        }
        UserPrincipal principal = currentUser();
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    private BorrowDtos.BorrowRecordResponse completeRenewal(BorrowRecord record) {
        if (record.getReturned()) {
            throw new BadRequestException("Returned books cannot be renewed.");
        }
        if (record.getDueDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Overdue books cannot be renewed.");
        }
        if (record.getRenewalCount() >= 1) {
            throw new BadRequestException("This book has already been renewed once.");
        }
        if (Boolean.TRUE.equals(record.getBook().getDamaged())) {
            throw new BadRequestException("Damaged books cannot be renewed.");
        }
        if (bookRequestRepository.existsByBookIdAndStatus(record.getBook().getId(), BookRequestStatus.PENDING)) {
            throw new BadRequestException("This book has a pending request and cannot be renewed right now.");
        }

        int extensionDays = record.getMember().getMembershipPlan() != null
                ? record.getMember().getMembershipPlan().getMaxBorrowDays()
                : defaultBorrowDays;
        record.setDueDate(record.getDueDate().plusDays(extensionDays));
        record.setRenewalCount(record.getRenewalCount() + 1);
        record.setLastRenewedAt(LocalDate.now());

        notificationService.createNotification(record.getMember().getEmail(),
                "Book renewed",
                "Book renewed: " + record.getBook().getTitle() + ", new due date: " + record.getDueDate());
        emailService.sendBookRenewedEmail(
                record.getMember().getEmail(),
                record.getMember().getFullName(),
                record.getBook().getTitle(),
                record.getDueDate()
        );
        return toResponse(record);
    }

    public List<BorrowDtos.BorrowRecordResponse> historyByMember(Long memberId) {
        membershipService.getMemberEntity(memberId);
        return borrowRecordRepository.findByMemberIdOrderByIssueDateDesc(memberId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<BorrowDtos.BorrowRecordResponse> activeBorrowings() {
        return borrowRecordRepository.findByReturnedFalse().stream().map(this::toResponse).toList();
    }

    public List<BorrowDtos.BorrowRecordResponse> myHistory() {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        return historyByMember(member.getId());
    }

    private BigDecimal calculatePenalty(LocalDate dueDate, LocalDate returnDate) {
        if (!returnDate.isAfter(dueDate)) {
            return BigDecimal.ZERO;
        }
        long overdueDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        return finePerDay.multiply(BigDecimal.valueOf(overdueDays));
    }

    private BigDecimal overduePaidAmount(BorrowRecord record, LocalDate asOfDate) {
        String ref = record.getOverduePaymentReference();
        if (ref == null || ref.isBlank()) {
            return BigDecimal.ZERO;
        }
        // Older records may have only a reference without amount/date. Treat as fully paid (demo-friendly).
        if (record.getOverduePaidAt() == null || record.getOverduePaidAmount() == null) {
            return calculatePenalty(record.getDueDate(), asOfDate);
        }
        return record.getOverduePaidAmount().max(BigDecimal.ZERO);
    }

    private BorrowDtos.OverdueItemResponse toOverdueItem(BorrowRecord record, LocalDate today) {
        long daysOverdue = ChronoUnit.DAYS.between(record.getDueDate(), today);
        BigDecimal totalFineToday = calculatePenalty(record.getDueDate(), today);
        BigDecimal paidAmount = record.getOverduePaidAmount() == null ? BigDecimal.ZERO : record.getOverduePaidAmount();
        BigDecimal outstanding = totalFineToday.subtract(paidAmount).max(BigDecimal.ZERO);
        boolean paid = outstanding.compareTo(BigDecimal.ZERO) == 0 && totalFineToday.compareTo(BigDecimal.ZERO) > 0;
        return new BorrowDtos.OverdueItemResponse(
                record.getId(),
                record.getBook().getId(),
                record.getBook().getTitle(),
                record.getDueDate(),
                Math.max(0, daysOverdue),
                totalFineToday,
                paidAmount,
                outstanding,
                paid,
                record.getOverduePaymentReference(),
                record.getOverduePaidAt()
        );
    }

    private BorrowDtos.BorrowRecordResponse toResponse(BorrowRecord record) {
        boolean overdue = !record.getReturned() && record.getDueDate().isBefore(LocalDate.now());
        return new BorrowDtos.BorrowRecordResponse(
                record.getId(),
                record.getMember().getId(),
                record.getMember().getFullName(),
                record.getBook().getId(),
                record.getBook().getTitle(),
                record.getIssueDate(),
                record.getDueDate(),
                record.getReturnDate(),
                record.getPenalty(),
                record.getFinePaid(),
                record.getReturned(),
                overdue,
                record.getRenewalCount(),
                record.getDamageReported(),
                record.getDamageFee(),
                record.getDamageFeePaid(),
                record.getDamagePaymentReference()
        );
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
