package com.librario.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "borrow_records")
public class BorrowRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate returnDate;

    @Column(nullable = false)
    private BigDecimal penalty;

    @Column(nullable = false)
    @Builder.Default
    private Boolean finePaid = true;

    private LocalDate finePaidAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean damageReported = false;

    @Column(length = 1000)
    private String damageNotes;

    @Column(nullable = false)
    @Builder.Default
    private BigDecimal damageFee = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Boolean damageFeePaid = false;

    private LocalDate damageFeePaidAt;

    private String damagePaymentProvider;

    private String damagePaymentReference;

    private String overduePaymentProvider;

    private String overduePaymentReference;

    @Column(nullable = false)
    @Builder.Default
    private BigDecimal overduePaidAmount = BigDecimal.ZERO;

    private LocalDate overduePaidAt;

    @Column(nullable = false)
    private Boolean returned;

    @Column(nullable = false)
    @Builder.Default
    private Integer renewalCount = 0;

    private LocalDate lastRenewedAt;
}
