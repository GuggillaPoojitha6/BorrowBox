
package com.borrowbox.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.borrowbox.enums.DepositRefundStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
    name = "deposit_transactions",
    indexes = {
        @Index(
            name = "idx_deposit_booking",
            columnList = "booking_id"
        ),
        @Index(
            name = "idx_deposit_borrower",
            columnList = "borrower_id"
        ),
        @Index(
            name = "idx_deposit_owner",
            columnList = "owner_id"
        )
    }
)
public class DepositTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "deposit_id")
    private Long depositId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "deposit_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal depositAmount;

    @Column(name = "deducted_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal deductedAmount = BigDecimal.ZERO;

    @Column(name = "refunded_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", nullable = false, length = 30)
    private DepositRefundStatus refundStatus = DepositRefundStatus.HELD;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(
        name = "transaction_reference",
        nullable = false,
        unique = true,
        length = 80
    )
    private String transactionReference;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "proposed_refund_amount", precision = 10, scale = 2)
    private BigDecimal proposedRefundAmount;

    @Column(name = "proposed_deduction_amount", precision = 10, scale = 2)
    private BigDecimal proposedDeductionAmount;

    @Column(name = "settlement_date")
    private LocalDate settlementDate;

    @Column(name = "settlement_time", length = 20)
    private String settlementTime;

    @Column(name = "settlement_location", length = 300)
    private String settlementLocation;

    @Column(name = "owner_confirmed", nullable = false)
    private boolean ownerConfirmed = false;

    @Column(name = "owner_confirmed_at")
    private Instant ownerConfirmedAt;

    @Column(name = "borrower_confirmed", nullable = false)
    private boolean borrowerConfirmed = false;

    @Column(name = "borrower_confirmed_at")
    private Instant borrowerConfirmedAt;

    @Column(name = "is_disputed", nullable = false)
    private boolean disputed = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {
            createdAt = Instant.now();
        }

        if (deductedAmount == null) {
            deductedAmount = BigDecimal.ZERO;
        }

        if (refundedAmount == null) {
            refundedAmount = BigDecimal.ZERO;
        }

        if (refundStatus == null) {
            refundStatus = DepositRefundStatus.HELD;
        }

        validateDeposit();
    }

    @PreUpdate
    protected void onUpdate() {
        validateDeposit();
    }

    private void validateDeposit() {

        if (booking == null || borrower == null || owner == null) {
            throw new IllegalArgumentException(
                "Booking, borrower and owner are required."
            );
        }

        if (depositAmount == null ||
                depositAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Deposit amount cannot be negative."
            );
        }

        if (deductedAmount == null ||
                deductedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Deducted amount cannot be negative."
            );
        }

        if (refundedAmount == null ||
                refundedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Refunded amount cannot be negative."
            );
        }

        if (deductedAmount.add(refundedAmount)
                .compareTo(depositAmount) > 0) {
            throw new IllegalArgumentException(
                "Deducted and refunded amounts cannot exceed the deposit."
            );
        }

        if (refundStatus == null) {
            throw new IllegalArgumentException(
                "Deposit status is required."
            );
        }

        if (transactionReference == null ||
                transactionReference.isBlank()) {
            throw new IllegalArgumentException(
                "Deposit record reference is required."
            );
        }
    }

    public Long getDepositId() { return depositId; }
    public void setDepositId(Long depositId) { this.depositId = depositId; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public User getBorrower() { return borrower; }
    public void setBorrower(User borrower) { this.borrower = borrower; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }

    public BigDecimal getDepositAmount() { return depositAmount; }
    public void setDepositAmount(BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    public BigDecimal getDeductedAmount() { return deductedAmount; }
    public void setDeductedAmount(BigDecimal deductedAmount) {
        this.deductedAmount = deductedAmount;
    }

    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public void setRefundedAmount(BigDecimal refundedAmount) {
        this.refundedAmount = refundedAmount;
    }

    public DepositRefundStatus getRefundStatus() { return refundStatus; }
    public void setRefundStatus(DepositRefundStatus refundStatus) {
        this.refundStatus = refundStatus;
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public BigDecimal getProposedRefundAmount() { return proposedRefundAmount; }
    public void setProposedRefundAmount(BigDecimal proposedRefundAmount) { this.proposedRefundAmount = proposedRefundAmount; }

    public BigDecimal getProposedDeductionAmount() { return proposedDeductionAmount; }
    public void setProposedDeductionAmount(BigDecimal proposedDeductionAmount) { this.proposedDeductionAmount = proposedDeductionAmount; }

    public LocalDate getSettlementDate() { return settlementDate; }
    public void setSettlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; }

    public String getSettlementTime() { return settlementTime; }
    public void setSettlementTime(String settlementTime) { this.settlementTime = settlementTime; }

    public String getSettlementLocation() { return settlementLocation; }
    public void setSettlementLocation(String settlementLocation) { this.settlementLocation = settlementLocation; }

    public boolean isOwnerConfirmed() { return ownerConfirmed; }
    public void setOwnerConfirmed(boolean ownerConfirmed) { this.ownerConfirmed = ownerConfirmed; }

    public Instant getOwnerConfirmedAt() { return ownerConfirmedAt; }
    public void setOwnerConfirmedAt(Instant ownerConfirmedAt) { this.ownerConfirmedAt = ownerConfirmedAt; }

    public boolean isBorrowerConfirmed() { return borrowerConfirmed; }
    public void setBorrowerConfirmed(boolean borrowerConfirmed) { this.borrowerConfirmed = borrowerConfirmed; }

    public Instant getBorrowerConfirmedAt() { return borrowerConfirmedAt; }
    public void setBorrowerConfirmedAt(Instant borrowerConfirmedAt) { this.borrowerConfirmedAt = borrowerConfirmedAt; }

    public boolean isDisputed() { return disputed; }
    public void setDisputed(boolean disputed) { this.disputed = disputed; }
}
