package com.librario.backend.repository;

import com.librario.backend.model.MembershipPurchase;
import com.librario.backend.model.MembershipPurchaseStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MembershipPurchaseRepository extends JpaRepository<MembershipPurchase, Long> {

    @EntityGraph(attributePaths = {"user", "membershipPlan"})
    List<MembershipPurchase> findByUserIdOrderByRequestedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "membershipPlan"})
    List<MembershipPurchase> findByStatusOrderByRequestedAtAsc(MembershipPurchaseStatus status);

    boolean existsByUserIdAndStatus(Long userId, MembershipPurchaseStatus status);

    boolean existsByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "membershipPlan"})
    Optional<MembershipPurchase> findDetailedById(Long id);

    void deleteByUserId(Long userId);
}
