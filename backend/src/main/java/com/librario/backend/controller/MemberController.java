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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MembershipService membershipService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<MemberDtos.MemberResponse> listMembers(@RequestParam(required = false) String query) {
        return membershipService.listMembers(query);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MemberResponse getMember(@PathVariable Long id) {
        return membershipService.getMember(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MemberResponse createMember(@Valid @RequestBody MemberDtos.MemberRequest request) {
        return membershipService.createMember(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public MemberDtos.MemberResponse updateMember(@PathVariable Long id, @Valid @RequestBody MemberDtos.MemberRequest request) {
        return membershipService.updateMember(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public void deleteMember(@PathVariable Long id) {
        membershipService.deleteMember(id);
    }
}
