package com.librario.backend.repository;

import com.librario.backend.model.BookRequest;
import com.librario.backend.model.BookRequestStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRequestRepository extends JpaRepository<BookRequest, Long> {

    boolean existsByMemberIdAndBookIdAndStatus(Long memberId, Long bookId, BookRequestStatus status);

    boolean existsByMemberId(Long memberId);

    boolean existsByBookIdAndStatus(Long bookId, BookRequestStatus status);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BookRequest> findByMemberIdOrderByRequestedAtDesc(Long memberId);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BookRequest> findByStatusOrderByRequestedAtAsc(BookRequestStatus status);

    @EntityGraph(attributePaths = {"member", "book"})
    Optional<BookRequest> findDetailedById(Long id);

    void deleteByMemberId(Long memberId);
}
