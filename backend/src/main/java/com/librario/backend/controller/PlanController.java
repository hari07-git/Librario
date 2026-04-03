package com.librario.backend.controller;

import com.librario.backend.dto.MemberDtos;
import com.librario.backend.service.MembershipService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans")
@RequiredArgsConstructor
public class PlanController {

    private final MembershipService membershipService;

    @GetMapping
    public List<MemberDtos.MembershipPlanResponse> listPlans() {
        return membershipService.listPlans();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public MemberDtos.MembershipPlanResponse createPlan(@Valid @RequestBody MemberDtos.MembershipPlanRequest request) {
        return membershipService.createPlan(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MemberDtos.MembershipPlanResponse updatePlan(
            @PathVariable Long id,
            @Valid @RequestBody MemberDtos.MembershipPlanRequest request
    ) {
        return membershipService.updatePlan(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deletePlan(@PathVariable Long id) {
        membershipService.deletePlan(id);
    }
}
