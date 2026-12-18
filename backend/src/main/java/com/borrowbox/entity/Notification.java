
package com.borrowbox.entity;

import java.time.Instant;

import com.borrowbox.enums.NotificationType;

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
    name = "notifications",
    indexes = {
        @Index(
            name = "idx_notifications_user_read_created",
            columnList = "user_id, is_read, created_at"
        ),
        @Index(
            name = "idx_notifications_reference",
            columnList = "reference_id"
        )
    }
)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long notificationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "message", nullable = false, length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 40)
    private NotificationType notificationType;

    @Column(name = "is_read", nullable = false)
    private boolean isRead = false;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (user == null) {
            throw new IllegalStateException("Notification user is required.");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalStateException("Notification title cannot be empty.");
        }

        if (message == null || message.isBlank()) {
            throw new IllegalStateException("Notification message cannot be empty.");
        }

        if (notificationType == null) {
            throw new IllegalStateException("Notification type is required.");
        }

        title = title.trim();
        message = message.trim();

        if (title.length() > 160 || message.length() > 500) {
            throw new IllegalStateException(
                "Notification title or message exceeds the allowed length."
            );
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getNotificationId() { return notificationId; }
    public void setNotificationId(Long notificationId) {
        this.notificationId = notificationId;
    }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public NotificationType getNotificationType() { return notificationType; }
    public void setNotificationType(NotificationType notificationType) {
        this.notificationType = notificationType;
    }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public Long getReferenceId() { return referenceId; }
    public void setReferenceId(Long referenceId) {
        this.referenceId = referenceId;
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
