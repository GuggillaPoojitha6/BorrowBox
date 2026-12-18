
package com.borrowbox.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
    name = "dispute_evidence",
    indexes = {
        @Index(name = "idx_evidence_dispute", columnList = "dispute_id"),
        @Index(name = "idx_evidence_uploaded_by", columnList = "uploaded_by")
    }
)
public class DisputeEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "evidence_id")
    private Long evidenceId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispute_id", nullable = false)
    private Dispute dispute;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    @Column(name = "caption", length = 300)
    private String caption;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    @PrePersist
    protected void onCreate() {

        if (uploadedAt == null) {
            uploadedAt = Instant.now();
        }

        validateEvidence();
    }

    @PreUpdate
    protected void onUpdate() {
        validateEvidence();
    }

    private void validateEvidence() {

        if (dispute == null) {
            throw new IllegalArgumentException(
                "Dispute is required for evidence."
            );
        }

        if (uploadedBy == null) {
            throw new IllegalArgumentException(
                "Evidence uploader is required."
            );
        }

        if (fileUrl == null || fileUrl.isBlank()) {
            throw new IllegalArgumentException(
                "Evidence file URL is required."
            );
        }
    }

    public Long getEvidenceId() { return evidenceId; }
    public void setEvidenceId(Long evidenceId) {
        this.evidenceId = evidenceId;
    }

    public Dispute getDispute() { return dispute; }
    public void setDispute(Dispute dispute) {
        this.dispute = dispute;
    }

    public User getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getCaption() { return caption; }
    public void setCaption(String caption) {
        this.caption = caption;
    }

    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}
