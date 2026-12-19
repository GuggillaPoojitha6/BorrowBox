
package com.borrowbox.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(
    name = "pickup_condition_reports",
    indexes = {
        @Index(
            name = "idx_pickup_report_recorded_by",
            columnList = "recorded_by"
        )
    }
)
public class PickupConditionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long reportId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Column(name = "condition_notes", nullable = false, length = 1000)
    private String conditionNotes;

    @Column(name = "photo_urls", length = 1500)
    private String photoUrls;

    @Column(name = "handover_verified", nullable = false)
    private boolean handoverVerified = false;

    @Column(name = "pickup_date")
    private LocalDate pickupDate;

    @Column(name = "pickup_time", length = 20)
    private String pickupTime;

    @Column(name = "meeting_location", length = 300)
    private String meetingLocation;

    @Column(name = "owner_confirmed", nullable = false)
    private boolean ownerConfirmed = false;

    @Column(name = "owner_confirmed_at")
    private Instant ownerConfirmedAt;

    @Column(name = "borrower_confirmed", nullable = false)
    private boolean borrowerConfirmed = false;

    @Column(name = "borrower_confirmed_at")
    private Instant borrowerConfirmedAt;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    @PrePersist
    protected void onCreate() {

        if (booking == null) {
            throw new IllegalStateException("Booking is required.");
        }

        if (recordedBy == null) {
            throw new IllegalStateException("Recorded by user is required.");
        }

        if (conditionNotes == null || conditionNotes.isBlank()) {
            throw new IllegalStateException("Condition notes are required.");
        }

        conditionNotes = conditionNotes.trim();

        if (conditionNotes.length() > 1000) {
            throw new IllegalStateException(
                "Condition notes cannot exceed 1000 characters."
            );
        }

        if (photoUrls != null) {
            photoUrls = photoUrls.trim();

            if (photoUrls.isEmpty()) {
                photoUrls = null;
            } else if (photoUrls.length() > 1500) {
                throw new IllegalStateException(
                    "Photo URLs cannot exceed 1500 characters."
                );
            }
        }

        if (recordedAt == null) {
            recordedAt = Instant.now();
        }
    }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public User getRecordedBy() { return recordedBy; }
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }

    public String getConditionNotes() { return conditionNotes; }
    public void setConditionNotes(String conditionNotes) {
        this.conditionNotes = conditionNotes;
    }

    public String getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }

    public boolean isHandoverVerified() { return handoverVerified; }
    public void setHandoverVerified(boolean handoverVerified) {
        this.handoverVerified = handoverVerified;
    }

    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }

    public LocalDate getPickupDate() { return pickupDate; }
    public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }

    public String getPickupTime() { return pickupTime; }
    public void setPickupTime(String pickupTime) { this.pickupTime = pickupTime; }

    public String getMeetingLocation() { return meetingLocation; }
    public void setMeetingLocation(String meetingLocation) { this.meetingLocation = meetingLocation; }

    public boolean isOwnerConfirmed() { return ownerConfirmed; }
    public void setOwnerConfirmed(boolean ownerConfirmed) { this.ownerConfirmed = ownerConfirmed; }

    public Instant getOwnerConfirmedAt() { return ownerConfirmedAt; }
    public void setOwnerConfirmedAt(Instant ownerConfirmedAt) { this.ownerConfirmedAt = ownerConfirmedAt; }

    public boolean isBorrowerConfirmed() { return borrowerConfirmed; }
    public void setBorrowerConfirmed(boolean borrowerConfirmed) { this.borrowerConfirmed = borrowerConfirmed; }

    public Instant getBorrowerConfirmedAt() { return borrowerConfirmedAt; }
    public void setBorrowerConfirmedAt(Instant borrowerConfirmedAt) { this.borrowerConfirmedAt = borrowerConfirmedAt; }
}
