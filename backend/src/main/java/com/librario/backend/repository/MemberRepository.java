package com.librario.backend.repository;

import com.librario.backend.model.Member;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
    @EntityGraph(attributePaths = "membershipPlan")
    List<Member> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String fullName, String email);

    @Override
    @EntityGraph(attributePaths = "membershipPlan")
    List<Member> findAll();

    @EntityGraph(attributePaths = "membershipPlan")
    Optional<Member> findWithMembershipPlanById(Long id);

    @EntityGraph(attributePaths = {"membershipPlan", "user"})
    Optional<Member> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"membershipPlan", "user"})
    Optional<Member> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    void deleteByUserId(Long userId);
}
