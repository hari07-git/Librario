package com.librario.backend.repository;

import com.librario.backend.model.Payment;
import com.librario.backend.model.PaymentStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {
            "user",
            "member",
            "borrowRecord",
            "borrowRecord.book",
            "membershipPurchase",
            "membershipPurchase.membershipPlan"
    })
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserId(Long userId);

    boolean existsByReferenceIgnoreCase(String reference);

    Optional<Payment> findTopByMembershipPurchaseIdOrderByCreatedAtDesc(Long membershipPurchaseId);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = :status
            """)
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);
}
