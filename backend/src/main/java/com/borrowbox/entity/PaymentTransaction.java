
package com.borrowbox.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.borrowbox.enums.PaymentStatus;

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
import jakarta.persistence.Table;

@Entity
@Table(
    name = "payment_transactions",
    indexes = {
        @Index(
            name = "idx_payment_booking",
            columnList = "booking_id"
        ),
        @Index(
            name = "idx_payment_payer",
            columnList = "payer_id"
        ),
        @Index(
            name = "idx_payment_payee",
            columnList = "payee_id"
        ),
        @Index(
            name = "idx_payment_status",
            columnList = "payment_status"
        )
    }
)
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payer_id", nullable = false)
    private User payer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payee_id", nullable = false)
    private User payee;

    @Column(name = "rental_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal rentalAmount;

    @Column(name = "platform_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal platformFee;

    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "payment_method", nullable = false, length = 50)
    private String paymentMethod = "MANUAL";

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "transaction_reference", nullable = false, unique = true, length = 80)
    private String transactionReference;

    @Column(name = "is_simulated", nullable = false)
    private boolean simulated = false;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "amount_reported", precision = 10, scale = 2)
    private BigDecimal amountReported;

    @Column(name = "exchange_date")
    private LocalDate exchangeDate;

    @Column(name = "exchange_time", length = 20)
    private String exchangeTime;

    @Column(name = "exchange_location", length = 300)
    private String exchangeLocation;

    @Column(name = "exchange_type", length = 60)
    private String exchangeType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by")
    private User reportedBy;

    @Column(name = "reported_at")
    private Instant reportedAt;

    @Column(name = "confirmed_amount", precision = 10, scale = 2)
    private BigDecimal confirmedAmount;

    @Column(name = "owner_acknowledgement_notes", length = 500)
    private String ownerAcknowledgementNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "acknowledged_by")
    private User acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "transaction_date")
    private Instant transactionDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        if (booking == null || payer == null || payee == null) {
            throw new IllegalStateException(
                "Booking, payer and payee are required."
            );
        }

        if (payer.getUserId() != null
                && payer.getUserId().equals(payee.getUserId())) {
            throw new IllegalStateException(
                "Payer and payee cannot be the same user."
            );
        }

        validateAmount(rentalAmount, "Rental amount");
        validateAmount(platformFee, "Platform fee");
        validateAmount(securityDeposit, "Security deposit");
        validateAmount(totalAmount, "Total amount");

        BigDecimal expectedTotal = rentalAmount
            .add(platformFee)
            .add(securityDeposit);

        if (totalAmount.compareTo(expectedTotal) != 0) {
            throw new IllegalStateException(
                "Total amount must equal rental amount + platform fee + security deposit."
            );
        }

        if (transactionReference == null
                || transactionReference.isBlank()) {
            throw new IllegalStateException(
                "Transaction reference is required."
            );
        }

        transactionReference = transactionReference.trim();

        if (transactionReference.length() > 80) {
            throw new IllegalStateException(
                "Transaction reference cannot exceed 80 characters."
            );
        }

        if (paymentMethod == null || paymentMethod.isBlank()) {
            paymentMethod = "MANUAL";
        } else {
            paymentMethod = paymentMethod.trim();
        }

        if (paymentStatus == null) {
            paymentStatus = PaymentStatus.PENDING;
        }

        // This is a manual ledger record, never a simulated payment.
        simulated = false;

        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (transactionDate == null) {
            transactionDate = now;
        }
    }

    private void validateAmount(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                fieldName + " cannot be null or negative."
            );
        }
    }

    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public User getPayer() { return payer; }
    public void setPayer(User payer) { this.payer = payer; }

    public User getPayee() { return payee; }
    public void setPayee(User payee) { this.payee = payee; }

    public BigDecimal getRentalAmount() { return rentalAmount; }
    public void setRentalAmount(BigDecimal rentalAmount) { this.rentalAmount = rentalAmount; }

    public BigDecimal getPlatformFee() { return platformFee; }
    public void setPlatformFee(BigDecimal platformFee) { this.platformFee = platformFee; }

    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = false; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getTransactionDate() { return transactionDate; }
    public void setTransactionDate(Instant transactionDate) { this.transactionDate = transactionDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public BigDecimal getAmountReported() { return amountReported; }
    public void setAmountReported(BigDecimal amountReported) { this.amountReported = amountReported; }

    public LocalDate getExchangeDate() { return exchangeDate; }
    public void setExchangeDate(LocalDate exchangeDate) { this.exchangeDate = exchangeDate; }

    public String getExchangeTime() { return exchangeTime; }
    public void setExchangeTime(String exchangeTime) { this.exchangeTime = exchangeTime; }

    public String getExchangeLocation() { return exchangeLocation; }
    public void setExchangeLocation(String exchangeLocation) { this.exchangeLocation = exchangeLocation; }

    public String getExchangeType() { return exchangeType; }
    public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }

    public User getReportedBy() { return reportedBy; }
    public void setReportedBy(User reportedBy) { this.reportedBy = reportedBy; }

    public Instant getReportedAt() { return reportedAt; }
    public void setReportedAt(Instant reportedAt) { this.reportedAt = reportedAt; }

    public BigDecimal getConfirmedAmount() { return confirmedAmount; }
    public void setConfirmedAmount(BigDecimal confirmedAmount) { this.confirmedAmount = confirmedAmount; }

    public String getOwnerAcknowledgementNotes() { return ownerAcknowledgementNotes; }
    public void setOwnerAcknowledgementNotes(String ownerAcknowledgementNotes) { this.ownerAcknowledgementNotes = ownerAcknowledgementNotes; }

    public User getAcknowledgedBy() { return acknowledgedBy; }
    public void setAcknowledgedBy(User acknowledgedBy) { this.acknowledgedBy = acknowledgedBy; }

    public Instant getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(Instant acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
}
