package com.librario.backend.service;

import com.librario.backend.dto.ReservationDtos;
import com.librario.backend.exception.BadRequestException;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.Book;
import com.librario.backend.model.Member;
import com.librario.backend.model.Reservation;
import com.librario.backend.model.ReservationStatus;
import com.librario.backend.repository.ReservationRepository;
import com.librario.backend.security.UserPrincipal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final MembershipService membershipService;
    private final BookService bookService;
    private final NotificationService notificationService;

    @Transactional
    public ReservationDtos.ReservationResponse createReservation(ReservationDtos.CreateReservationRequest request) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        Book book = bookService.findBook(request.bookId());

        if (Boolean.TRUE.equals(book.getDamaged())) {
            throw new BadRequestException("Damaged books cannot be reserved.");
        }
        if (book.getAvailableCopies() > 0) {
            throw new BadRequestException("This book is currently available. Borrow it from the catalog instead of reserving.");
        }
        boolean alreadyReserved = reservationRepository.existsByMemberIdAndBookIdAndStatusIn(
                member.getId(),
                book.getId(),
                List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED, ReservationStatus.READY_FOR_PICKUP, ReservationStatus.FULFILLED)
        );
        if (alreadyReserved) {
            throw new BadRequestException("You already have a reservation for this book.");
        }

        Reservation saved = reservationRepository.save(Reservation.builder()
                .member(member)
                .book(book)
                .status(ReservationStatus.PENDING)
                .reservedAt(LocalDateTime.now())
                .build());

        notificationService.createNotification(
                member.getEmail(),
                "Reservation placed",
                "Reservation placed for: " + book.getTitle() + ". Wait for staff approval.",
                "RESERVATION",
                "/app/reservations"
        );
        return toResponse(saved);
    }

    public List<ReservationDtos.ReservationResponse> myReservations() {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        return reservationRepository.findByMemberIdOrderByReservedAtDesc(member.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ReservationDtos.ReservationResponse> pendingReservations() {
        return reservationRepository.findByStatusOrderByReservedAtAsc(ReservationStatus.PENDING).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ReservationDtos.ReservationResponse> readyReservations() {
        return reservationRepository.findByStatusOrderByReservedAtAsc(ReservationStatus.READY_FOR_PICKUP).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ReservationDtos.ReservationResponse approve(Long reservationId) {
        Reservation reservation = reservationRepository.findDetailedById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BadRequestException("Reservation is already processed.");
        }
        reservation.setStatus(ReservationStatus.APPROVED);
        reservation.setProcessedAt(LocalDateTime.now());
        notificationService.createNotification(
                reservation.getMember().getEmail(),
                "Reservation approved",
                "Reservation approved for: " + reservation.getBook().getTitle() + ". You will be notified when it becomes available.",
                "RESERVATION",
                "/app/reservations"
        );
        return toResponse(reservation);
    }

    @Transactional
    public ReservationDtos.ReservationResponse reject(Long reservationId) {
        Reservation reservation = reservationRepository.findDetailedById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BadRequestException("Reservation is already processed.");
        }
        reservation.setStatus(ReservationStatus.REJECTED);
        reservation.setProcessedAt(LocalDateTime.now());
        notificationService.createNotification(
                reservation.getMember().getEmail(),
                "Reservation rejected",
                "Reservation rejected for: " + reservation.getBook().getTitle() + ".",
                "RESERVATION",
                "/app/reservations"
        );
        return toResponse(reservation);
    }

    @Transactional
    public ReservationDtos.ReservationResponse cancelMyReservation(Long reservationId) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        Reservation reservation = reservationRepository.findDetailedById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        if (!reservation.getMember().getId().equals(member.getId())) {
            throw new NotFoundException("Reservation not found.");
        }
        if (reservation.getStatus() == ReservationStatus.CANCELLED || reservation.getStatus() == ReservationStatus.REJECTED) {
            return toResponse(reservation);
        }
        if (reservation.getStatus() == ReservationStatus.FULFILLED) {
            throw new BadRequestException("This reservation is already fulfilled.");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setProcessedAt(LocalDateTime.now());
        notificationService.createNotification(
                member.getEmail(),
                "Reservation cancelled",
                "Reservation cancelled for: " + reservation.getBook().getTitle() + ".",
                "RESERVATION",
                "/app/reservations"
        );
        return toResponse(reservation);
    }

    @Transactional
    public Reservation markFulfilled(Reservation reservation) {
        reservation.setStatus(ReservationStatus.FULFILLED);
        reservation.setFulfilledAt(LocalDateTime.now());
        return reservation;
    }

    @Transactional
    public Reservation markReadyForPickup(Reservation reservation, LocalDateTime expiresAt) {
        reservation.setStatus(ReservationStatus.READY_FOR_PICKUP);
        reservation.setReadyAt(LocalDateTime.now());
        reservation.setExpiresAt(expiresAt);
        return reservation;
    }

    @Transactional
    public Reservation markExpired(Reservation reservation) {
        reservation.setStatus(ReservationStatus.EXPIRED);
        reservation.setProcessedAt(LocalDateTime.now());
        return reservation;
    }

    @Transactional
    public ReservationDtos.ReservationResponse fulfillByStaff(Long reservationId) {
        Reservation reservation = reservationRepository.findDetailedById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        if (reservation.getStatus() != ReservationStatus.READY_FOR_PICKUP) {
            throw new BadRequestException("Only ready reservations can be fulfilled.");
        }
        markFulfilled(reservation);
        notificationService.createNotification(
                reservation.getMember().getEmail(),
                "Reservation fulfilled",
                "Reservation fulfilled for: " + reservation.getBook().getTitle() + ".",
                "RESERVATION",
                "/app/reservations"
        );
        return toResponse(reservation);
    }

    private ReservationDtos.ReservationResponse toResponse(Reservation reservation) {
        return new ReservationDtos.ReservationResponse(
                reservation.getId(),
                reservation.getMember().getId(),
                reservation.getMember().getFullName(),
                reservation.getBook().getId(),
                reservation.getBook().getTitle(),
                reservation.getStatus().name(),
                reservation.getReservedAt(),
                reservation.getProcessedAt(),
                reservation.getReadyAt(),
                reservation.getExpiresAt(),
                reservation.getFulfilledAt()
        );
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
