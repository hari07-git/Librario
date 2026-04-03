package com.librario.backend.controller;

import com.librario.backend.dto.BorrowDtos;
import com.librario.backend.service.BorrowService;
import com.librario.backend.service.BookRequestService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/borrow-records")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;
    private final BookRequestService bookRequestService;

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<BorrowDtos.BorrowRecordResponse> activeBorrowings() {
        return borrowService.activeBorrowings();
    }

    @GetMapping("/member/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<BorrowDtos.BorrowRecordResponse> memberHistory(@PathVariable Long memberId) {
        return borrowService.historyByMember(memberId);
    }

    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse issueBook(@Valid @RequestBody BorrowDtos.IssueBookRequest request) {
        return borrowService.issueBook(request);
    }

    @PostMapping("/return")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse returnBook(@Valid @RequestBody BorrowDtos.ReturnBookRequest request) {
        return borrowService.returnBook(request);
    }

    @PostMapping("/{borrowRecordId}/fine-paid")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse markFinePaid(@PathVariable Long borrowRecordId, @RequestParam boolean paid) {
        return borrowService.markFinePaid(borrowRecordId, paid);
    }

    @PostMapping("/{borrowRecordId}/collect-offline-fine")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse collectOfflineFine(
            @PathVariable Long borrowRecordId,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) String reference
    ) {
        return borrowService.collectOfflineFine(borrowRecordId, provider, reference);
    }

    @PostMapping("/{borrowRecordId}/collect-offline-damage")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse collectOfflineDamageFee(
            @PathVariable Long borrowRecordId,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) String reference
    ) {
        return borrowService.collectOfflineDamageFee(borrowRecordId, provider, reference);
    }

    @PostMapping("/renew")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BorrowRecordResponse renewBook(@Valid @RequestBody BorrowDtos.RenewBookRequest request) {
        return borrowService.renewBook(request);
    }

    @PostMapping("/my-return")
    @PreAuthorize("hasRole('MEMBER')")
    public BorrowDtos.BorrowRecordResponse myReturnBook(@Valid @RequestBody BorrowDtos.ReturnBookRequest request) {
        return borrowService.myReturnBook(request);
    }

    @PostMapping("/my-renew")
    @PreAuthorize("hasRole('MEMBER')")
    public BorrowDtos.BorrowRecordResponse myRenewBook(@Valid @RequestBody BorrowDtos.RenewBookRequest request) {
        return borrowService.myRenewBook(request);
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('MEMBER')")
    public java.util.List<BorrowDtos.BorrowRecordResponse> myHistory() {
        return borrowService.myHistory();
    }

    @GetMapping("/my-overdues")
    @PreAuthorize("hasRole('MEMBER')")
    public List<BorrowDtos.OverdueItemResponse> myOverdues() {
        return borrowService.myOverdues();
    }

    @PostMapping("/my-overdues/pay-demo")
    @PreAuthorize("hasRole('MEMBER')")
    public BorrowDtos.OverdueItemResponse payMyOverdue(@Valid @RequestBody BorrowDtos.OverduePaymentRequest request) {
        return borrowService.payMyOverdueDemo(request);
    }

    @PostMapping("/requests")
    @PreAuthorize("hasRole('MEMBER')")
    public BorrowDtos.BookRequestResponse createRequest(@Valid @RequestBody BorrowDtos.BookRequestCreateRequest request) {
        return bookRequestService.createRequest(request);
    }

    @GetMapping("/requests/my")
    @PreAuthorize("hasRole('MEMBER')")
    public java.util.List<BorrowDtos.BookRequestResponse> myRequests() {
        return bookRequestService.myRequests();
    }

    @GetMapping("/requests/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public java.util.List<BorrowDtos.BookRequestResponse> pendingRequests() {
        return bookRequestService.pendingRequests();
    }

    @PostMapping("/requests/{requestId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BookRequestResponse approveRequest(
            @PathVariable Long requestId,
            @RequestBody(required = false) BorrowDtos.DecisionRequest body
    ) {
        return bookRequestService.approveRequest(requestId, body == null ? null : body.note());
    }

    @PostMapping("/requests/{requestId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowDtos.BookRequestResponse rejectRequest(
            @PathVariable Long requestId,
            @RequestBody(required = false) BorrowDtos.DecisionRequest body
    ) {
        return bookRequestService.rejectRequest(requestId, body == null ? null : body.note());
    }
}
