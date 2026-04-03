package com.librario.backend.service;

import com.librario.backend.exception.BadRequestException;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Value("${spring.mail.username:}")
    private String fromAddress;

    public void sendPasswordResetEmail(String recipient, String fullName, String resetLink, String token) {
        ensureMailConfiguredOrThrow("Email is not configured. Set MAIL_USERNAME and MAIL_PASSWORD before requesting resets.");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario password reset");
        message.setText("""
                Hello %s,

                We received a password reset request for your Librario account.

                Reset link:
                %s?token=%s

                If your frontend does not read the link automatically, use this reset token:
                %s

                This link expires in 30 minutes.

                If you did not request this, you can ignore this email.
                """.formatted(fullName, resetLink, token, token));

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new BadRequestException("Failed to send password reset email: " + exception.getMessage());
        }
    }

    public void sendRegistrationOtp(String recipient, String fullName, String otp) {
        ensureMailConfiguredOrThrow("Email is not configured. Set MAIL_USERNAME and MAIL_PASSWORD before requesting OTP verification.");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario email verification OTP");
        message.setText("""
                Hello %s,

                Your Librario verification OTP is:
                %s

                This OTP expires in 10 minutes.
                """.formatted(fullName, otp));

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new BadRequestException("Failed to send OTP email: " + exception.getMessage());
        }
    }

    public void sendLibrarianWelcomeEmail(String recipient, String fullName, String temporaryPassword) {
        ensureMailConfiguredOrThrow("Email is not configured. Set MAIL_USERNAME and MAIL_PASSWORD before creating librarian accounts.");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario librarian account created");
        message.setText("""
                Hello %s,

                Your Librario librarian account has been created by the admin team.

                Role:
                Librarian

                Login email:
                %s

                Temporary password:
                %s

                Please sign in and change your password after first login.
                """.formatted(fullName, recipient, temporaryPassword));

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new BadRequestException("Failed to send librarian welcome email: " + exception.getMessage());
        }
    }

    @Async("mailExecutor")
    public void sendBookIssuedEmail(String recipient, String fullName, String bookTitle, LocalDate dueDate, BigDecimal finePerDay) {
        if (!isMailConfigured()) {
            log.warn("Skipping issue email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario book issued");
        message.setText("""
                Hello %s,

                Your book has been issued successfully.

                Book:
                %s

                Due date:
                %s

                Overdue fine:
                Rs. %s per day
                """.formatted(fullName, bookTitle, dueDate, finePerDay));

        sendBestEffort(message, "issue email");
    }

    @Async("mailExecutor")
    public void sendBookReturnedEmail(
            String recipient,
            String fullName,
            String bookTitle,
            LocalDate returnDate,
            BigDecimal penalty,
            Boolean damageReported,
            BigDecimal damageFee
    ) {
        if (!isMailConfigured()) {
            log.warn("Skipping return email (mail not configured) for {}", recipient);
            return;
        }

        String damageLine = Boolean.TRUE.equals(damageReported)
                ? "Damage reported: Yes (Fee: Rs. %s)".formatted(damageFee)
                : "Damage reported: No";

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario book returned");
        message.setText("""
                Hello %s,

                Your returned book has been processed.

                Book:
                %s

                Return date:
                %s

                %s

                Penalty:
                Rs. %s
                """.formatted(fullName, bookTitle, returnDate, damageLine, penalty));

        sendBestEffort(message, "return email");
    }

    @Async("mailExecutor")
    public void sendBookRenewedEmail(String recipient, String fullName, String bookTitle, LocalDate dueDate) {
        if (!isMailConfigured()) {
            log.warn("Skipping renewal email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario book renewed");
        message.setText("""
                Hello %s,

                Your borrowed book has been renewed successfully.

                Book:
                %s

                New due date:
                %s
                """.formatted(fullName, bookTitle, dueDate));

        sendBestEffort(message, "renewal email");
    }

    @Async("mailExecutor")
    public void sendDueSoonEmail(String recipient, String fullName, String bookTitle, LocalDate dueDate) {
        if (!isMailConfigured()) {
            log.warn("Skipping due-soon email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario due date reminder");
        message.setText("""
                Hello %s,

                Your borrowed book is due soon.

                Book:
                %s

                Due date:
                %s
                """.formatted(fullName, bookTitle, dueDate));

        sendBestEffort(message, "due reminder email");
    }

    @Async("mailExecutor")
    public void sendOverdueEmail(String recipient, String fullName, String bookTitle, LocalDate dueDate, BigDecimal finePerDay) {
        if (!isMailConfigured()) {
            log.warn("Skipping overdue email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario overdue notice");
        message.setText("""
                Hello %s,

                Your borrowed book is overdue.

                Book:
                %s

                Original due date:
                %s

                Current overdue rate:
                Rs. %s per day
                """.formatted(fullName, bookTitle, dueDate, finePerDay));

        sendBestEffort(message, "overdue reminder email");
    }

    @Async("mailExecutor")
    public void sendBorrowRequestRejectedEmail(String recipient, String fullName, String bookTitle) {
        if (!isMailConfigured()) {
            log.warn("Skipping request rejected email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario borrow request update");
        message.setText("""
                Hello %s,

                Your borrow request was rejected.

                Book:
                %s

                You can request a different book from the catalog.
                """.formatted(fullName, bookTitle));

        sendBestEffort(message, "request rejected email");
    }

    @Async("mailExecutor")
    public void sendReservationReadyEmail(String recipient, String fullName, String bookTitle, java.time.LocalDateTime expiresAt) {
        if (!isMailConfigured()) {
            log.warn("Skipping reservation ready email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario reservation ready for pickup");
        message.setText("""
                Hello %s,

                Your reserved book is ready for pickup.

                Book:
                %s

                Pickup window ends:
                %s
                """.formatted(fullName, bookTitle, expiresAt));

        sendBestEffort(message, "reservation ready email");
    }

    @Async("mailExecutor")
    public void sendReservationExpiredEmail(String recipient, String fullName, String bookTitle) {
        if (!isMailConfigured()) {
            log.warn("Skipping reservation expired email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario reservation expired");
        message.setText("""
                Hello %s,

                Your reservation has expired.

                Book:
                %s

                You can place a new reservation from the catalog if needed.
                """.formatted(fullName, bookTitle));

        sendBestEffort(message, "reservation expired email");
    }

    @Async("mailExecutor")
    public void sendOverduePaymentReceivedEmail(String recipient, String fullName, String bookTitle, BigDecimal amount, String reference) {
        if (!isMailConfigured()) {
            log.warn("Skipping overdue payment email (mail not configured) for {}", recipient);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Librario overdue fine payment received");
        message.setText("""
                Hello %s,

                We have recorded your overdue fine payment.

                Book:
                %s

                Amount paid:
                Rs. %s

                Reference:
                %s
                """.formatted(fullName, bookTitle, amount, reference));

        sendBestEffort(message, "overdue payment email");
    }

    private boolean isMailConfigured() {
        return fromAddress != null && !fromAddress.isBlank();
    }

    private void ensureMailConfiguredOrThrow(String message) {
        if (fromAddress == null || fromAddress.isBlank()) {
            throw new BadRequestException(message);
        }
    }

    private void send(SimpleMailMessage message, String errorPrefix) {
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new BadRequestException(errorPrefix + exception.getMessage());
        }
    }

    private void sendBestEffort(SimpleMailMessage message, String label) {
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            log.warn("Failed to send {} to {}: {}", label, String.join(",", message.getTo()), exception.getMessage());
        } catch (Exception exception) {
            log.warn("Unexpected failure sending {} to {}: {}", label, String.join(",", message.getTo()), exception.toString());
        }
    }
}
