package com.librario.backend.service;

import com.librario.backend.model.Book;
import com.librario.backend.model.BorrowRecord;
import com.librario.backend.model.ReservationStatus;
import com.librario.backend.repository.BookRepository;
import com.librario.backend.repository.BorrowRecordRepository;
import com.librario.backend.repository.ReservationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LibraryScheduler {

    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRepository bookRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Value("${app.library.fine-per-day}")
    private BigDecimal finePerDay;

    @Value("${app.library.reservation-pickup-hours:48}")
    private Integer reservationPickupHours;

    @Scheduled(cron = "0 0 8 * * *")
    public void sendDailyLibraryAlerts() {
        sendDueSoonReminders();
        sendOverdueAlerts();
        sendLowStockAlerts();
        sendDamagedBookAlerts();
        processApprovedReservations();
        expireReadyReservations();
    }

    private void sendDueSoonReminders() {
        LocalDate dueDate = LocalDate.now().plusDays(2);
        List<BorrowRecord> dueSoon = borrowRecordRepository.findByReturnedFalseAndDueDate(dueDate);
        for (BorrowRecord record : dueSoon) {
            String title = "Due date reminder";
            if (notificationService.hasRecentNotification(record.getMember().getEmail(), title, LocalDateTime.now().minusHours(20))) {
                continue;
            }
            notificationService.createNotification(
                    record.getMember().getEmail(),
                    title,
                    "Your borrowed book \"" + record.getBook().getTitle() + "\" is due on " + record.getDueDate() + ".",
                    "REMINDER",
                    "/app/my-books"
            );
            emailService.sendDueSoonEmail(
                    record.getMember().getEmail(),
                    record.getMember().getFullName(),
                    record.getBook().getTitle(),
                    record.getDueDate()
            );
        }
    }

    private void sendOverdueAlerts() {
        List<BorrowRecord> overdue = borrowRecordRepository.findByReturnedFalseAndDueDateBefore(LocalDate.now());
        for (BorrowRecord record : overdue) {
            String title = "Overdue book alert";
            if (notificationService.hasRecentNotification(record.getMember().getEmail(), title, LocalDateTime.now().minusHours(20))) {
                continue;
            }
            notificationService.createNotification(
                    record.getMember().getEmail(),
                    title,
                    "Your borrowed book \"" + record.getBook().getTitle() + "\" is overdue. Fine: Rs. " + finePerDay + " per day.",
                    "REMINDER",
                    "/app/overdues"
            );
            emailService.sendOverdueEmail(
                    record.getMember().getEmail(),
                    record.getMember().getFullName(),
                    record.getBook().getTitle(),
                    record.getDueDate(),
                    finePerDay
            );
        }
    }

    private void sendLowStockAlerts() {
        List<Book> lowStockBooks = bookRepository.findAll().stream()
                .filter(book -> !Boolean.TRUE.equals(book.getDamaged()))
                .filter(book -> book.getAvailableCopies() <= book.getLowStockThreshold())
                .toList();
        for (Book book : lowStockBooks) {
            String title = "Low stock alert · " + book.getTitle();
            if (notificationService.hasRecentNotification("ROLE_ADMIN", title, LocalDateTime.now().minusHours(20))) {
                continue;
            }
            String message = "Low stock detected for \"" + book.getTitle() + "\". Available copies: "
                    + book.getAvailableCopies() + " of " + book.getTotalCopies() + ".";
            notificationService.createRoleNotification("ROLE_ADMIN", title, message);
            notificationService.createRoleNotification("ROLE_LIBRARIAN", title, message);
        }
    }

    private void sendDamagedBookAlerts() {
        List<Book> damagedBooks = bookRepository.findByDamagedTrue();
        for (Book book : damagedBooks) {
            String title = "Damaged book report · " + book.getTitle();
            if (notificationService.hasRecentNotification("ROLE_ADMIN", title, LocalDateTime.now().minusHours(20))) {
                continue;
            }
            String message = "Damaged book marked: \"" + book.getTitle() + "\" by " + book.getAuthor() + ".";
            notificationService.createRoleNotification("ROLE_ADMIN", title, message);
            notificationService.createRoleNotification("ROLE_LIBRARIAN", title, message);
        }
    }

    private void processApprovedReservations() {
        List<com.librario.backend.model.Reservation> approved = reservationRepository
                .findByStatusOrderByReservedAtAsc(ReservationStatus.APPROVED);
        for (var reservation : approved) {
            if (reservation.getBook().getAvailableCopies() <= 0) {
                continue;
            }
            String title = "Reserved book ready for pickup · " + reservation.getBook().getTitle();
            if (notificationService.hasRecentNotification(reservation.getMember().getEmail(), title, LocalDateTime.now().minusHours(20))) {
                continue;
            }
            reservationService.markReadyForPickup(reservation, LocalDateTime.now().plusHours(reservationPickupHours));
            notificationService.createNotification(
                    reservation.getMember().getEmail(),
                    title,
                    "Your reserved book is now available. Please pick it up within " + reservationPickupHours + " hours or the reservation will expire.",
                    "RESERVATION",
                    "/app/books"
            );
            emailService.sendReservationReadyEmail(
                    reservation.getMember().getEmail(),
                    reservation.getMember().getFullName(),
                    reservation.getBook().getTitle(),
                    reservation.getExpiresAt()
            );
        }
    }

    private void expireReadyReservations() {
        List<com.librario.backend.model.Reservation> ready = reservationRepository
                .findByStatusOrderByReservedAtAsc(ReservationStatus.READY_FOR_PICKUP);
        LocalDateTime now = LocalDateTime.now();
        for (var reservation : ready) {
            if (reservation.getExpiresAt() == null || reservation.getExpiresAt().isAfter(now)) {
                continue;
            }
            reservationService.markExpired(reservation);
            String title = "Reservation expired · " + reservation.getBook().getTitle();
            if (!notificationService.hasRecentNotification(reservation.getMember().getEmail(), title, now.minusHours(20))) {
                notificationService.createNotification(
                        reservation.getMember().getEmail(),
                        title,
                        "Your reservation has expired. You can place a new reservation if needed.",
                        "RESERVATION",
                        "/app/reservations"
                );
                emailService.sendReservationExpiredEmail(
                        reservation.getMember().getEmail(),
                        reservation.getMember().getFullName(),
                        reservation.getBook().getTitle()
                );
            }
        }
    }
}
