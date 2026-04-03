package com.librario.backend.controller;

import com.librario.backend.dto.MemberDtos;
import com.librario.backend.service.MembershipService;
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
@RequestMapping("/api/membership-purchases")
@RequiredArgsConstructor
public class MembershipPurchaseController {

    private final MembershipService membershipService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('MEMBER')")
    public MemberDtos.MembershipOverviewResponse myMembershipOverview() {
        return membershipService.myMembershipOverview();
    }

    @GetMapping("/me/history")
    @PreAuthorize("hasRole('MEMBER')")
    public List<MemberDtos.MembershipPurchaseResponse> myMembershipPurchases() {
        return membershipService.myMembershipPurchases();
    }

    @PostMapping
    @PreAuthorize("hasRole('MEMBER')")
    public MemberDtos.MembershipPurchaseResponse createMembershipPurchase(
            @Valid @RequestBody MemberDtos.MembershipPurchaseRequest request
    ) {
        return membershipService.createMembershipPurchase(request.membershipPlanId());
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<MemberDtos.MembershipPurchaseResponse> pendingMembershipPurchases() {
        return membershipService.pendingMembershipPurchases();
    }

    @PostMapping("/{purchaseId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MembershipPurchaseResponse approveMembershipPurchase(@PathVariable Long purchaseId) {
        return membershipService.approveMembershipPurchase(purchaseId);
    }

    @PostMapping("/{purchaseId}/approve-offline")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MembershipPurchaseResponse approveMembershipPurchaseOffline(
            @PathVariable Long purchaseId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String provider,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String reference
    ) {
        return membershipService.approveMembershipPurchaseOffline(purchaseId, provider, reference);
    }

    @PostMapping("/{purchaseId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MembershipPurchaseResponse rejectMembershipPurchase(
            @PathVariable Long purchaseId,
            @RequestBody(required = false) MemberDtos.DecisionRequest body
    ) {
        return membershipService.rejectMembershipPurchase(purchaseId, body == null ? null : body.note());
    }
}
