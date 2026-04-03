package com.librario.backend.controller;

import com.librario.backend.dto.ReservationDtos;
import com.librario.backend.service.ReservationService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @PreAuthorize("hasRole('MEMBER')")
    public ReservationDtos.ReservationResponse create(@Valid @RequestBody ReservationDtos.CreateReservationRequest request) {
        return reservationService.createReservation(request);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('MEMBER')")
    public List<ReservationDtos.ReservationResponse> myReservations() {
        return reservationService.myReservations();
    }

    @PostMapping("/{reservationId}/cancel")
    @PreAuthorize("hasRole('MEMBER')")
    public ReservationDtos.ReservationResponse cancel(@PathVariable Long reservationId) {
        return reservationService.cancelMyReservation(reservationId);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<ReservationDtos.ReservationResponse> pending() {
        return reservationService.pendingReservations();
    }

    @GetMapping("/ready")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<ReservationDtos.ReservationResponse> ready() {
        return reservationService.readyReservations();
    }

    @PostMapping("/{reservationId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ReservationDtos.ReservationResponse approve(@PathVariable Long reservationId) {
        return reservationService.approve(reservationId);
    }

    @PostMapping("/{reservationId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ReservationDtos.ReservationResponse reject(@PathVariable Long reservationId) {
        return reservationService.reject(reservationId);
    }

    @PostMapping("/{reservationId}/fulfill")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ReservationDtos.ReservationResponse fulfill(@PathVariable Long reservationId) {
        return reservationService.fulfillByStaff(reservationId);
    }
}
