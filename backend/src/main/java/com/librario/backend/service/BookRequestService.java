package com.librario.backend.service;

import com.librario.backend.dto.BorrowDtos;
import com.librario.backend.exception.BadRequestException;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.BookRequest;
import com.librario.backend.model.BookRequestStatus;
import com.librario.backend.model.Member;
import com.librario.backend.repository.BookRequestRepository;
import com.librario.backend.security.UserPrincipal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookRequestService {

    private final BookRequestRepository bookRequestRepository;
    private final MembershipService membershipService;
    private final BookService bookService;
    private final BorrowService borrowService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Transactional
    public BorrowDtos.BookRequestResponse createRequest(BorrowDtos.BookRequestCreateRequest request) {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        var book = bookService.findBook(request.bookId());
        if (Boolean.TRUE.equals(book.getDamaged())) {
            throw new BadRequestException("Damaged books are not available for borrowing.");
        }
        if (bookRequestRepository.existsByMemberIdAndBookIdAndStatus(member.getId(), request.bookId(), BookRequestStatus.PENDING)) {
            throw new BadRequestException("You already have a pending request for this book.");
        }
        BookRequest entity = bookRequestRepository.save(BookRequest.builder()
                .member(member)
                .book(book)
                .status(BookRequestStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build());

        notificationService.createNotification(
                member.getEmail(),
                "Borrow request pending",
                "Borrow request submitted for \"" + book.getTitle() + "\". Wait for admin/librarian approval."
        );
        return toResponse(entity);
    }

    public List<BorrowDtos.BookRequestResponse> myRequests() {
        Member member = membershipService.getMemberByUserId(currentUser().getId());
        return bookRequestRepository.findByMemberIdOrderByRequestedAtDesc(member.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<BorrowDtos.BookRequestResponse> pendingRequests() {
        return bookRequestRepository.findByStatusOrderByRequestedAtAsc(BookRequestStatus.PENDING).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BorrowDtos.BookRequestResponse approveRequest(Long requestId, String note) {
        long startedAt = System.currentTimeMillis();
        BookRequest request = bookRequestRepository.findDetailedById(requestId)
                .orElseThrow(() -> new NotFoundException("Book request not found"));
        if (request.getStatus() != BookRequestStatus.PENDING) {
            throw new BadRequestException("Request is already processed.");
        }
        log.info("Approving book request {} (memberId={}, bookId={})", requestId, request.getMember().getId(), request.getBook().getId());
        request.setStatus(BookRequestStatus.APPROVED);
        request.setProcessedAt(LocalDateTime.now());
        request.setStaffNote(note == null || note.isBlank() ? null : note.trim());

        // The issue flow sends the member an email ("book issued") plus an in-app notification.
        borrowService.issueBook(new BorrowDtos.IssueBookRequest(request.getMember().getId(), request.getBook().getId()));

        notificationService.createNotification(
                request.getMember().getEmail(),
                "Borrow request approved",
                "Approved: \"" + request.getBook().getTitle() + "\". Your book is now issued to your account."
        );
        log.info("Approved book request {} in {}ms", requestId, (System.currentTimeMillis() - startedAt));
        return toResponse(request);
    }

    @Transactional
    public BorrowDtos.BookRequestResponse rejectRequest(Long requestId, String note) {
        BookRequest request = bookRequestRepository.findDetailedById(requestId)
                .orElseThrow(() -> new NotFoundException("Book request not found"));
        if (request.getStatus() != BookRequestStatus.PENDING) {
            throw new BadRequestException("Request is already processed.");
        }
        request.setStatus(BookRequestStatus.REJECTED);
        request.setProcessedAt(LocalDateTime.now());
        request.setStaffNote(note == null || note.isBlank() ? null : note.trim());

        notificationService.createNotification(
                request.getMember().getEmail(),
                "Borrow request rejected",
                "Rejected: \"" + request.getBook().getTitle() + "\". You can request another book from the catalog."
        );
        emailService.sendBorrowRequestRejectedEmail(
                request.getMember().getEmail(),
                request.getMember().getFullName(),
                request.getBook().getTitle()
        );
        return toResponse(request);
    }

    private BorrowDtos.BookRequestResponse toResponse(BookRequest request) {
        return new BorrowDtos.BookRequestResponse(
                request.getId(),
                request.getMember().getId(),
                request.getMember().getFullName(),
                request.getBook().getId(),
                request.getBook().getTitle(),
                request.getStatus().name(),
                request.getRequestedAt().toLocalDate(),
                request.getStaffNote()
        );
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
