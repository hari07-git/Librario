package com.librario.backend.repository;

import com.librario.backend.model.Reservation;
import com.librario.backend.model.ReservationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByMemberIdAndBookIdAndStatusIn(Long memberId, Long bookId, List<ReservationStatus> statuses);

    boolean existsByMemberId(Long memberId);

    @EntityGraph(attributePaths = {"member", "book"})
    List<Reservation> findByMemberIdOrderByReservedAtDesc(Long memberId);

    @EntityGraph(attributePaths = {"member", "book"})
    List<Reservation> findByStatusOrderByReservedAtAsc(ReservationStatus status);

    @EntityGraph(attributePaths = {"member", "book"})
    Optional<Reservation> findDetailedById(Long id);
}
