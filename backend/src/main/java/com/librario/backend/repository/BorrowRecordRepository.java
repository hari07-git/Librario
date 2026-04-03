package com.librario.backend.repository;

import com.librario.backend.model.BorrowRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {
    @EntityGraph(attributePaths = {"member", "book"})
    List<BorrowRecord> findByMemberIdOrderByIssueDateDesc(Long memberId);

    long countByMemberIdAndReturnedFalse(Long memberId);

    boolean existsByMemberId(Long memberId);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BorrowRecord> findByReturnedFalse();

    long countByReturnedFalse();

    long countByReturnedFalseAndDueDateBefore(LocalDate dueDate);

    @EntityGraph(attributePaths = {"member", "book"})
    Optional<BorrowRecord> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BorrowRecord> findByReturnedFalseAndDueDate(LocalDate dueDate);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BorrowRecord> findByReturnedFalseAndDueDateBefore(LocalDate dueDate);

    @EntityGraph(attributePaths = {"member", "book"})
    List<BorrowRecord> findByMemberIdAndReturnedFalseAndDueDateBefore(Long memberId, LocalDate dueDate);

    boolean existsByMemberIdAndBookIdAndReturnedFalse(Long memberId, Long bookId);

    void deleteByMemberId(Long memberId);

    @Query("""
            select count(br) from BorrowRecord br
            where br.issueDate between :from and :to
            """)
    long countIssuedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select count(br) from BorrowRecord br
            where br.returnDate is not null and br.returnDate between :from and :to
            """)
    long countReturnedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(br.penalty), 0) from BorrowRecord br
            where br.returnDate is not null and br.returnDate between :from and :to and br.finePaid = true
            """)
    java.math.BigDecimal sumPaidFinesBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(br.penalty), 0) from BorrowRecord br
            where br.returned = true and br.penalty > 0 and br.finePaid = false
            """)
    java.math.BigDecimal sumUnpaidFines();

    interface TopBookRow {
        Long getBookId();
        String getTitle();
        String getAuthor();
        Long getBorrows();
    }

    @Query("""
            select b.id as bookId, b.title as title, b.author as author, count(br.id) as borrows
            from BorrowRecord br join br.book b
            where br.issueDate between :from and :to
            group by b.id, b.title, b.author
            order by count(br.id) desc
            """)
    List<TopBookRow> topBorrowedBooks(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
