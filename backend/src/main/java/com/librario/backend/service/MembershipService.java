package com.librario.backend.service;

import com.librario.backend.dto.MemberDtos;
import com.librario.backend.exception.BadRequestException;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.Member;
import com.librario.backend.model.MembershipPurchase;
import com.librario.backend.model.MembershipPurchaseStatus;
import com.librario.backend.model.MembershipPlan;
import com.librario.backend.model.User;
import com.librario.backend.repository.MemberRepository;
import com.librario.backend.repository.MembershipPurchaseRepository;
import com.librario.backend.repository.MembershipPlanRepository;
import com.librario.backend.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.librario.backend.security.UserPrincipal;

@Service
@RequiredArgsConstructor
public class MembershipService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;
    private final MembershipPurchaseRepository membershipPurchaseRepository;
    private final UserRepository userRepository;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public List<MemberDtos.MembershipPlanResponse> listPlans() {
        return planRepository.findAll().stream().map(this::toPlanResponse).toList();
    }

    @Transactional
    public MemberDtos.MembershipPlanResponse createPlan(MemberDtos.MembershipPlanRequest request) {
        MembershipPlan plan = planRepository.save(MembershipPlan.builder()
                .name(request.name())
                .durationInDays(request.durationInDays())
                .maxBorrowDays(request.maxBorrowDays())
                .maxActiveBorrows(request.maxActiveBorrows())
                .fee(request.fee())
                .build());
        return toPlanResponse(plan);
    }

    @Transactional
    public MemberDtos.MembershipPlanResponse updatePlan(Long id, MemberDtos.MembershipPlanRequest request) {
        MembershipPlan plan = getPlanEntity(id);
        plan.setName(request.name());
        plan.setDurationInDays(request.durationInDays());
        plan.setMaxBorrowDays(request.maxBorrowDays());
        plan.setMaxActiveBorrows(request.maxActiveBorrows());
        plan.setFee(request.fee());
        return toPlanResponse(plan);
    }

    public void deletePlan(Long id) {
        planRepository.delete(getPlanEntity(id));
    }

    public List<MemberDtos.MemberResponse> listMembers(String query) {
        List<Member> members = (query == null || query.isBlank())
                ? memberRepository.findAll()
                : memberRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(query, query);
        return members.stream().map(this::toMemberResponse).toList();
    }

    public MemberDtos.MemberResponse getMember(Long id) {
        return toMemberResponse(getMemberEntity(id));
    }

    @Transactional
    public MemberDtos.MemberResponse createMember(MemberDtos.MemberRequest request) {
        if (memberRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BadRequestException("Member email already exists.");
        }
        MembershipPlan plan = getPlanEntity(request.membershipPlanId());
        LocalDate joinDate = request.joinDate() != null ? request.joinDate() : LocalDate.now();
        Member member = memberRepository.save(Member.builder()
                .fullName(request.fullName())
                .email(request.email())
                .phone(request.phone())
                .joinDate(joinDate)
                .expiryDate(joinDate.plusDays(plan.getDurationInDays()))
                .active(request.active() == null || request.active())
                .membershipPlan(plan)
                .build());
        return toMemberResponse(member);
    }

    @Transactional
    public MemberDtos.MemberResponse updateMember(Long id, MemberDtos.MemberRequest request) {
        Member member = getMemberEntity(id);
        if (!member.getEmail().equalsIgnoreCase(request.email()) && memberRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BadRequestException("Member email already exists.");
        }
        MembershipPlan plan = getPlanEntity(request.membershipPlanId());
        LocalDate joinDate = request.joinDate() != null ? request.joinDate() : member.getJoinDate();

        member.setFullName(request.fullName());
        member.setEmail(request.email());
        member.setPhone(request.phone());
        member.setJoinDate(joinDate);
        member.setExpiryDate(joinDate.plusDays(plan.getDurationInDays()));
        member.setActive(request.active() == null ? member.getActive() : request.active());
        member.setMembershipPlan(plan);
        return toMemberResponse(member);
    }

    public void deleteMember(Long id) {
        memberRepository.delete(getMemberEntity(id));
    }

    public Member getMemberEntity(Long id) {
        return memberRepository.findWithMembershipPlanById(id)
                .orElseThrow(() -> new NotFoundException("Member not found"));
    }

    public MembershipPlan getPlanEntity(Long id) {
        return planRepository.findById(id).orElseThrow(() -> new NotFoundException("Membership plan not found"));
    }

    @Transactional
    public Member createApprovedMember(User user, Long planId) {
        MembershipPlan plan = getPlanEntity(planId);
        if (memberRepository.existsByEmailIgnoreCase(user.getEmail())) {
            throw new BadRequestException("A member record already exists for this user.");
        }
        LocalDate joinDate = LocalDate.now();
        return memberRepository.save(Member.builder()
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone() == null ? "N/A" : user.getPhone())
                .joinDate(joinDate)
                .expiryDate(joinDate.plusDays(plan.getDurationInDays()))
                .active(true)
                .user(user)
                .membershipPlan(plan)
                .build());
    }

    public Member getMemberByUserId(Long userId) {
        return memberRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("No approved membership found for this user."));
    }

    public MemberDtos.MembershipOverviewResponse myMembershipOverview() {
        MemberDtos.MemberResponse activeMembership = memberRepository.findByUserId(currentUser().getId())
                .map(this::toMemberResponse)
                .orElse(null);

        MemberDtos.MembershipPurchaseResponse latestPurchaseRequest = membershipPurchaseRepository
                .findByUserIdOrderByRequestedAtDesc(currentUser().getId())
                .stream()
                .findFirst()
                .map(this::toPurchaseResponse)
                .orElse(null);

        return new MemberDtos.MembershipOverviewResponse(activeMembership, latestPurchaseRequest);
    }

    public List<MemberDtos.MembershipPurchaseResponse> myMembershipPurchases() {
        return membershipPurchaseRepository.findByUserIdOrderByRequestedAtDesc(currentUser().getId()).stream()
                .map(this::toPurchaseResponse)
                .toList();
    }

    public List<MemberDtos.MembershipPurchaseResponse> pendingMembershipPurchases() {
        return membershipPurchaseRepository.findByStatusOrderByRequestedAtAsc(MembershipPurchaseStatus.PENDING).stream()
                .map(this::toPurchaseResponse)
                .toList();
    }

    @Transactional
    public MemberDtos.MembershipPurchaseResponse createMembershipPurchase(Long planId) {
        User user = currentUserEntity();
        if (membershipPurchaseRepository.existsByUserIdAndStatus(user.getId(), MembershipPurchaseStatus.PENDING)) {
            throw new BadRequestException("You already have a membership payment waiting for admin approval.");
        }

        MembershipPlan plan = getPlanEntity(planId);
        MembershipPurchase purchase = membershipPurchaseRepository.save(MembershipPurchase.builder()
                .user(user)
                .membershipPlan(plan)
                .amount(plan.getFee())
                .paymentProvider("Razorpay Demo")
                .paymentReference("RZP-DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .status(MembershipPurchaseStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build());
        paymentService.recordMembershipPayment(purchase);
        return toPurchaseResponse(purchase);
    }

    @Transactional
    public MemberDtos.MembershipPurchaseResponse approveMembershipPurchase(Long purchaseId) {
        MembershipPurchase purchase = membershipPurchaseRepository.findDetailedById(purchaseId)
                .orElseThrow(() -> new NotFoundException("Membership purchase not found."));
        if (purchase.getStatus() != MembershipPurchaseStatus.PENDING) {
            throw new BadRequestException("Membership purchase is already processed.");
        }
        purchase.setStatus(MembershipPurchaseStatus.APPROVED);
        purchase.setProcessedAt(LocalDateTime.now());
        purchase.setAdminNote(null);
        activateMembership(purchase.getUser(), purchase.getMembershipPlan());
        notificationService.createNotification(
                purchase.getUser().getEmail(),
                "Membership approved",
                "Your membership for " + purchase.getMembershipPlan().getName() + " is now active.",
                "MEMBERSHIP",
                "/app/membership"
        );
        return toPurchaseResponse(purchase);
    }

    @Transactional
    public MemberDtos.MembershipPurchaseResponse approveMembershipPurchaseOffline(Long purchaseId, String provider, String reference) {
        MembershipPurchase purchase = membershipPurchaseRepository.findDetailedById(purchaseId)
                .orElseThrow(() -> new NotFoundException("Membership purchase not found."));
        if (purchase.getStatus() != MembershipPurchaseStatus.PENDING) {
            throw new BadRequestException("Membership purchase is already processed.");
        }

        String resolvedProvider = (provider == null || provider.isBlank()) ? "Offline Cash" : provider.trim();
        String resolvedReference = (reference == null || reference.isBlank())
                ? "CASH-MEM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : reference.trim();

        purchase.setPaymentProvider(resolvedProvider);
        purchase.setPaymentReference(resolvedReference);
        purchase.setStatus(MembershipPurchaseStatus.APPROVED);
        purchase.setProcessedAt(LocalDateTime.now());
        purchase.setAdminNote("Offline payment collected.");

        paymentService.recordOrUpdateMembershipPayment(purchase, resolvedProvider, resolvedReference);
        activateMembership(purchase.getUser(), purchase.getMembershipPlan());

        notificationService.createNotification(
                purchase.getUser().getEmail(),
                "Membership approved (offline)",
                "Offline payment recorded for " + purchase.getMembershipPlan().getName() + ". Reference: " + resolvedReference,
                "MEMBERSHIP",
                "/app/membership"
        );

        return toPurchaseResponse(purchase);
    }

    @Transactional
    public MemberDtos.MembershipPurchaseResponse rejectMembershipPurchase(Long purchaseId, String note) {
        MembershipPurchase purchase = membershipPurchaseRepository.findDetailedById(purchaseId)
                .orElseThrow(() -> new NotFoundException("Membership purchase not found."));
        if (purchase.getStatus() != MembershipPurchaseStatus.PENDING) {
            throw new BadRequestException("Membership purchase is already processed.");
        }
        purchase.setStatus(MembershipPurchaseStatus.REJECTED);
        purchase.setProcessedAt(LocalDateTime.now());
        purchase.setAdminNote(note == null || note.isBlank() ? null : note.trim());
        notificationService.createNotification(
                purchase.getUser().getEmail(),
                "Membership rejected",
                "Your membership payment request was rejected." + (purchase.getAdminNote() != null ? " Note: " + purchase.getAdminNote() : ""),
                "MEMBERSHIP",
                "/app/membership"
        );
        return toPurchaseResponse(purchase);
    }

    @Transactional
    public Member activateMembership(User user, MembershipPlan plan) {
        return memberRepository.findByUserId(user.getId())
                .map(member -> renewExistingMembership(member, plan, user))
                .orElseGet(() -> memberRepository.save(Member.builder()
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .phone(user.getPhone() == null ? "N/A" : user.getPhone())
                        .joinDate(LocalDate.now())
                        .expiryDate(LocalDate.now().plusDays(plan.getDurationInDays()))
                        .active(true)
                        .user(user)
                        .membershipPlan(plan)
                        .build()));
    }

    private Member renewExistingMembership(Member member, MembershipPlan plan, User user) {
        LocalDate baseDate = member.getExpiryDate() != null && member.getExpiryDate().isAfter(LocalDate.now())
                ? member.getExpiryDate()
                : LocalDate.now();
        member.setFullName(user.getFullName());
        member.setEmail(user.getEmail());
        member.setPhone(user.getPhone() == null ? "N/A" : user.getPhone());
        member.setActive(true);
        member.setMembershipPlan(plan);
        member.setExpiryDate(baseDate.plusDays(plan.getDurationInDays()));
        return member;
    }

    private MemberDtos.MembershipPlanResponse toPlanResponse(MembershipPlan plan) {
        return new MemberDtos.MembershipPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getDurationInDays(),
                plan.getMaxBorrowDays(),
                plan.getMaxActiveBorrows(),
                plan.getFee()
        );
    }

    private MemberDtos.MemberResponse toMemberResponse(Member member) {
        return new MemberDtos.MemberResponse(
                member.getId(),
                member.getFullName(),
                member.getEmail(),
                member.getPhone(),
                member.getJoinDate(),
                member.getExpiryDate(),
                member.getActive(),
                toPlanResponse(member.getMembershipPlan())
        );
    }

    private MemberDtos.MembershipPurchaseResponse toPurchaseResponse(MembershipPurchase purchase) {
        return new MemberDtos.MembershipPurchaseResponse(
                purchase.getId(),
                purchase.getUser().getId(),
                purchase.getUser().getFullName(),
                purchase.getMembershipPlan().getId(),
                purchase.getMembershipPlan().getName(),
                purchase.getAmount(),
                purchase.getPaymentProvider(),
                purchase.getPaymentReference(),
                purchase.getStatus().name(),
                purchase.getRequestedAt(),
                purchase.getProcessedAt(),
                purchase.getAdminNote()
        );
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private User currentUserEntity() {
        UserPrincipal principal = currentUser();
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new NotFoundException("User not found."));
    }
}
