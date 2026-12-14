package com.borrowbox.entity;

import com.borrowbox.enums.DisputeStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "disputes")
public class Dispute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dispute_id")
    private Long disputeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "raised_by", nullable = false)
    private User raisedBy;

    @Column(name = "reason", nullable = false, length = 160)
    private String reason;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "evidence_image", length = 500)
    private String evidenceImage;

    @Enumerated(EnumType.STRING)
    @Column(name = "dispute_status", nullable = false, length = 30)
    private DisputeStatus disputeStatus = DisputeStatus.OPEN;

    @Column(name = "admin_remarks", length = 1000)
    private String adminRemarks;

    @Column(name = "resolution_notes", length = 1000)
    private String resolutionNotes;

    @Column(name = "refund_adjustment", precision = 10, scale = 2)
    private BigDecimal refundAdjustment = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @OneToMany(mappedBy = "dispute", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DisputeEvidence> evidenceList = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = Instant.now();
        if (this.disputeStatus == null) this.disputeStatus = DisputeStatus.OPEN;
        if (this.refundAdjustment == null) this.refundAdjustment = BigDecimal.ZERO;
    }

    public Long getDisputeId() { return disputeId; }
    public void setDisputeId(Long disputeId) { this.disputeId = disputeId; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public User getRaisedBy() { return raisedBy; }
    public void setRaisedBy(User raisedBy) { this.raisedBy = raisedBy; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getEvidenceImage() { return evidenceImage; }
    public void setEvidenceImage(String evidenceImage) { this.evidenceImage = evidenceImage; }
    public DisputeStatus getDisputeStatus() { return disputeStatus; }
    public void setDisputeStatus(DisputeStatus disputeStatus) { this.disputeStatus = disputeStatus; }
    public String getAdminRemarks() { return adminRemarks; }
    public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    public BigDecimal getRefundAdjustment() { return refundAdjustment; }
    public void setRefundAdjustment(BigDecimal refundAdjustment) { this.refundAdjustment = refundAdjustment; }
    public User getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(User resolvedBy) { this.resolvedBy = resolvedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public List<DisputeEvidence> getEvidenceList() { return evidenceList; }
    public void setEvidenceList(List<DisputeEvidence> evidenceList) { this.evidenceList = evidenceList; }
}
