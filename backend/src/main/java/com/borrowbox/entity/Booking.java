
package com.borrowbox.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.PricingPeriod;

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
    name = "bookings",
    indexes = {
        @Index(name = "idx_booking_item_dates",
               columnList = "item_id, start_date, end_date"),
        @Index(name = "idx_booking_owner_status",
               columnList = "owner_id, booking_status"),
        @Index(name = "idx_booking_borrower_status",
               columnList = "borrower_id, booking_status")
    }
)
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "request_id", unique = true)
    private Long requestId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "rental_days", nullable = false)
    private Integer rentalDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_period", nullable = false, length = 15)
    private PricingPeriod pricingPeriod = PricingPeriod.DAY;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "daily_rent", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRent;

    @Column(name = "rental_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal rentalAmount;

    @Column(name = "platform_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;

    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit = BigDecimal.ZERO;

    @Column(name = "total_rent", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalRent;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "borrower_message", length = 500)
    private String borrowerMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 25)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    @Column(name = "pickup_code", length = 20)
    private String pickupCode;

    @Column(name = "proposed_return_date")
    private LocalDate proposedReturnDate;

    @Column(name = "proposed_return_time", length = 20)
    private String proposedReturnTime;

    @Column(name = "proposed_return_location", length = 300)
    private String proposedReturnLocation;

    @Column(name = "return_requested_at")
    private Instant returnRequestedAt;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (requestedAt == null) {
            requestedAt = now;
        }

        updatedAt = now;

        if (bookingStatus == null) {
            bookingStatus = BookingStatus.PENDING;
        }

        if (pricingPeriod == null) {
            pricingPeriod = PricingPeriod.DAY;
        }

        if (platformFee == null) {
            platformFee = BigDecimal.ZERO;
        }

        if (securityDeposit == null) {
            securityDeposit = BigDecimal.ZERO;
        }

        validateBooking();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
        validateBooking();
    }

    private void validateBooking() {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                "Booking start date and end date are required."
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                "Booking end date cannot be before start date."
            );
        }

        if (rentalDays == null || rentalDays <= 0) {
            throw new IllegalArgumentException(
                "Rental days must be greater than zero."
            );
        }

        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Unit price cannot be negative."
            );
        }

        if (dailyRent == null || dailyRent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Daily rent cannot be negative."
            );
        }

        if (rentalAmount == null || rentalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Rental amount cannot be negative."
            );
        }

        if (platformFee == null || platformFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Platform fee cannot be negative."
            );
        }

        if (securityDeposit == null ||
                securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Security deposit cannot be negative."
            );
        }

        if (totalRent == null || totalRent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Total rent cannot be negative."
            );
        }

        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Total amount cannot be negative."
            );
        }
    }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }

    public User getBorrower() { return borrower; }
    public void setBorrower(User borrower) { this.borrower = borrower; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public Integer getRentalDays() { return rentalDays; }
    public void setRentalDays(Integer rentalDays) { this.rentalDays = rentalDays; }

    public PricingPeriod getPricingPeriod() { return pricingPeriod; }
    public void setPricingPeriod(PricingPeriod pricingPeriod) {
        this.pricingPeriod = pricingPeriod;
    }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getDailyRent() { return dailyRent; }
    public void setDailyRent(BigDecimal dailyRent) { this.dailyRent = dailyRent; }

    public BigDecimal getRentalAmount() { return rentalAmount; }
    public void setRentalAmount(BigDecimal rentalAmount) {
        this.rentalAmount = rentalAmount;
    }

    public BigDecimal getPlatformFee() { return platformFee; }
    public void setPlatformFee(BigDecimal platformFee) {
        this.platformFee = platformFee;
    }

    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) {
        this.securityDeposit = securityDeposit;
    }

    public BigDecimal getTotalRent() { return totalRent; }
    public void setTotalRent(BigDecimal totalRent) { this.totalRent = totalRent; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getBorrowerMessage() { return borrowerMessage; }
    public void setBorrowerMessage(String borrowerMessage) {
        this.borrowerMessage = borrowerMessage;
    }

    public BookingStatus getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(BookingStatus bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public String getPickupCode() { return pickupCode; }
    public void setPickupCode(String pickupCode) { this.pickupCode = pickupCode; }

    public LocalDate getProposedReturnDate() { return proposedReturnDate; }
    public void setProposedReturnDate(LocalDate proposedReturnDate) { this.proposedReturnDate = proposedReturnDate; }

    public String getProposedReturnTime() { return proposedReturnTime; }
    public void setProposedReturnTime(String proposedReturnTime) { this.proposedReturnTime = proposedReturnTime; }

    public String getProposedReturnLocation() { return proposedReturnLocation; }
    public void setProposedReturnLocation(String proposedReturnLocation) { this.proposedReturnLocation = proposedReturnLocation; }

    public Instant getReturnRequestedAt() { return returnRequestedAt; }
    public void setReturnRequestedAt(Instant returnRequestedAt) { this.returnRequestedAt = returnRequestedAt; }

    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant requestedAt) {
        this.requestedAt = requestedAt;
    }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
