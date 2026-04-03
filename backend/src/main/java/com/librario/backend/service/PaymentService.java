package com.librario.backend.service;

import com.librario.backend.dto.PaymentDtos;
import com.librario.backend.model.BorrowRecord;
import com.librario.backend.model.Member;
import com.librario.backend.model.MembershipPurchase;
import com.librario.backend.model.Payment;
import com.librario.backend.model.PaymentStatus;
import com.librario.backend.model.PaymentType;
import com.librario.backend.model.User;
import com.librario.backend.repository.PaymentRepository;
import com.librario.backend.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public List<PaymentDtos.PaymentResponse> myPayments() {
        UserPrincipal principal = currentUser();
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(principal.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public Payment recordMembershipPayment(MembershipPurchase purchase) {
        return paymentRepository.save(Payment.builder()
                .user(purchase.getUser())
                .member(null)
                .membershipPurchase(purchase)
                .type(PaymentType.MEMBERSHIP)
                .amount(purchase.getAmount())
                .provider(purchase.getPaymentProvider())
                .reference(purchase.getPaymentReference())
                .status(PaymentStatus.PAID)
                .createdAt(purchase.getRequestedAt())
                .paidAt(purchase.getRequestedAt())
                .build());
    }

    @Transactional
    public Payment recordOrUpdateMembershipPayment(MembershipPurchase purchase, String provider, String reference) {
        String resolvedProvider = (provider == null || provider.isBlank()) ? "Offline Cash" : provider.trim();
        String resolvedReference = (reference == null || reference.isBlank())
                ? "CASH-MEM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : reference.trim();

        Payment payment = paymentRepository.findTopByMembershipPurchaseIdOrderByCreatedAtDesc(purchase.getId())
                .orElseGet(() -> Payment.builder()
                        .user(purchase.getUser())
                        .member(null)
                        .membershipPurchase(purchase)
                        .type(PaymentType.MEMBERSHIP)
                        .amount(purchase.getAmount())
                        .createdAt(LocalDateTime.now())
                        .build());

        payment.setProvider(resolvedProvider);
        payment.setReference(resolvedReference);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        if (payment.getAmount() == null) {
            payment.setAmount(purchase.getAmount());
        }
        if (payment.getCreatedAt() == null) {
            payment.setCreatedAt(LocalDateTime.now());
        }
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment recordOverduePayment(User user, Member member, BorrowRecord record, BigDecimal amount, String provider, String reference) {
        return paymentRepository.save(Payment.builder()
                .user(user)
                .member(member)
                .borrowRecord(record)
                .type(PaymentType.OVERDUE_FINE)
                .amount(amount)
                .provider(provider)
                .reference(reference)
                .status(PaymentStatus.PAID)
                .createdAt(LocalDateTime.now())
                .paidAt(LocalDateTime.now())
                .build());
    }

    @Transactional
    public Payment recordDamageFeePayment(User user, Member member, BorrowRecord record, BigDecimal amount, String provider, String reference) {
        return paymentRepository.save(Payment.builder()
                .user(user)
                .member(member)
                .borrowRecord(record)
                .type(PaymentType.DAMAGE_FEE)
                .amount(amount)
                .provider(provider)
                .reference(reference)
                .status(PaymentStatus.PAID)
                .createdAt(LocalDateTime.now())
                .paidAt(LocalDateTime.now())
                .build());
    }

    private PaymentDtos.PaymentResponse toResponse(Payment payment) {
        String bookTitle = payment.getBorrowRecord() != null ? payment.getBorrowRecord().getBook().getTitle() : null;
        String planName = payment.getMembershipPurchase() != null ? payment.getMembershipPurchase().getMembershipPlan().getName() : null;
        return new PaymentDtos.PaymentResponse(
                payment.getId(),
                payment.getType(),
                payment.getAmount(),
                payment.getProvider(),
                payment.getReference(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getPaidAt(),
                payment.getBorrowRecord() != null ? payment.getBorrowRecord().getId() : null,
                bookTitle,
                payment.getMembershipPurchase() != null ? payment.getMembershipPurchase().getId() : null,
                planName
        );
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
