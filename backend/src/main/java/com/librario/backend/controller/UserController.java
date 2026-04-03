package com.librario.backend.controller;

import com.librario.backend.dto.AuthDtos;
import com.librario.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @GetMapping("/me")
    public AuthDtos.ProfileResponse myProfile() {
        return authService.myProfile();
    }

    @PutMapping("/me")
    public AuthDtos.ProfileResponse updateProfile(@Valid @RequestBody AuthDtos.ProfileUpdateRequest request) {
        return authService.updateProfile(request);
    }

    @DeleteMapping("/me")
    public com.librario.backend.dto.ApiResponse deleteMyAccount() {
        return authService.deleteMyAccount();
    }

    @PostMapping("/me/delete")
    public com.librario.backend.dto.ApiResponse deleteMyAccountWithPassword(
            @Valid @RequestBody AuthDtos.DeleteAccountRequest request
    ) {
        return authService.deleteMyAccountWithPassword(request);
    }

    @PostMapping("/librarians")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.ProfileResponse createLibrarian(@Valid @RequestBody AuthDtos.CreateLibrarianRequest request) {
        return authService.createLibrarian(request);
    }

    @GetMapping("/pending-approvals")
    @PreAuthorize("hasRole('ADMIN')")
    public java.util.List<AuthDtos.ProfileResponse> pendingApprovals() {
        return authService.pendingApprovals();
    }

    @PostMapping("/pending-approvals/{userId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.ProfileResponse approveMember(
            @PathVariable Long userId,
            @RequestBody AuthDtos.ApprovalRequest request
    ) {
        return authService.approveMember(userId, request.membershipPlanId());
    }
}
