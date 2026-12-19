package com.borrowbox.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "return_condition_reports")
public class ReturnConditionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long reportId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verified_by", nullable = false)
    private User verifiedBy;

    @Column(name = "condition_notes", nullable = false, length = 1000)
    private String conditionNotes;

    @Column(name = "item_condition", length = 40)
    private String itemCondition;

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Column(name = "return_time", length = 20)
    private String returnTime;

    @Column(name = "return_location", length = 300)
    private String returnLocation;

    @Column(name = "damage_found", nullable = false)
    private boolean damageFound = false;

    @Column(name = "deduction_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal deductionAmount = BigDecimal.ZERO;

    @Column(name = "photo_urls", length = 1500)
    private String photoUrls;

    @Column(name = "owner_confirmed", nullable = false)
    private boolean ownerConfirmed = false;

    @Column(name = "owner_confirmed_at")
    private Instant ownerConfirmedAt;

    @Column(name = "borrower_confirmed", nullable = false)
    private boolean borrowerConfirmed = false;

    @Column(name = "borrower_confirmed_at")
    private Instant borrowerConfirmedAt;

    @Column(name = "verified_at", nullable = false, updatable = false)
    private Instant verifiedAt;

    @PrePersist
    protected void onCreate() {
        if (this.verifiedAt == null) this.verifiedAt = Instant.now();
        if (this.deductionAmount == null) this.deductionAmount = BigDecimal.ZERO;
    }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }
    public String getConditionNotes() { return conditionNotes; }
    public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
    public String getItemCondition() { return itemCondition; }
    public void setItemCondition(String itemCondition) { this.itemCondition = itemCondition; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public String getReturnTime() { return returnTime; }
    public void setReturnTime(String returnTime) { this.returnTime = returnTime; }
    public String getReturnLocation() { return returnLocation; }
    public void setReturnLocation(String returnLocation) { this.returnLocation = returnLocation; }
    public boolean isDamageFound() { return damageFound; }
    public void setDamageFound(boolean damageFound) { this.damageFound = damageFound; }
    public BigDecimal getDeductionAmount() { return deductionAmount; }
    public void setDeductionAmount(BigDecimal deductionAmount) { this.deductionAmount = deductionAmount; }
    public String getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
    public boolean isOwnerConfirmed() { return ownerConfirmed; }
    public void setOwnerConfirmed(boolean ownerConfirmed) { this.ownerConfirmed = ownerConfirmed; }
    public Instant getOwnerConfirmedAt() { return ownerConfirmedAt; }
    public void setOwnerConfirmedAt(Instant ownerConfirmedAt) { this.ownerConfirmedAt = ownerConfirmedAt; }
    public boolean isBorrowerConfirmed() { return borrowerConfirmed; }
    public void setBorrowerConfirmed(boolean borrowerConfirmed) { this.borrowerConfirmed = borrowerConfirmed; }
    public Instant getBorrowerConfirmedAt() { return borrowerConfirmedAt; }
    public void setBorrowerConfirmedAt(Instant borrowerConfirmedAt) { this.borrowerConfirmedAt = borrowerConfirmedAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
}
