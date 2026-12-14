package com.borrowbox.entity;

import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.PricingPeriod;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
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

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.requestedAt = now;
        this.updatedAt = now;
        if (this.bookingStatus == null) this.bookingStatus = BookingStatus.PENDING;
        if (this.pricingPeriod == null) this.pricingPeriod = PricingPeriod.DAY;
        if (this.securityDeposit == null) this.securityDeposit = BigDecimal.ZERO;
        if (this.platformFee == null) this.platformFee = BigDecimal.ZERO;
        if (this.rentalAmount == null && this.totalRent != null) this.rentalAmount = this.totalRent;
        if (this.unitPrice == null && this.dailyRent != null) this.unitPrice = this.dailyRent;
        if (this.totalAmount == null && this.rentalAmount != null) {
            this.totalAmount = this.rentalAmount.add(this.platformFee).add(this.securityDeposit);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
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
    public void setPricingPeriod(PricingPeriod pricingPeriod) { this.pricingPeriod = pricingPeriod; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getDailyRent() { return dailyRent; }
    public void setDailyRent(BigDecimal dailyRent) { this.dailyRent = dailyRent; }
    public BigDecimal getRentalAmount() { return rentalAmount; }
    public void setRentalAmount(BigDecimal rentalAmount) { this.rentalAmount = rentalAmount; }
    public BigDecimal getPlatformFee() { return platformFee; }
    public void setPlatformFee(BigDecimal platformFee) { this.platformFee = platformFee; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
    public BigDecimal getTotalRent() { return totalRent; }
    public void setTotalRent(BigDecimal totalRent) { this.totalRent = totalRent; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getBorrowerMessage() { return borrowerMessage; }
    public void setBorrowerMessage(String borrowerMessage) { this.borrowerMessage = borrowerMessage; }
    public BookingStatus getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(BookingStatus bookingStatus) { this.bookingStatus = bookingStatus; }
    public String getPickupCode() { return pickupCode; }
    public void setPickupCode(String pickupCode) { this.pickupCode = pickupCode; }
    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant requestedAt) { this.requestedAt = requestedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
