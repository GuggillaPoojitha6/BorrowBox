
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
    name = "conversations",
    indexes = {
        @Index(
            name = "idx_conversation_item",
            columnList = "item_id"
        ),
        @Index(
            name = "idx_conversation_owner_borrower",
            columnList = "owner_id, borrower_id"
        ),
        @Index(
            name = "idx_conversation_booking",
            columnList = "booking_id"
        )
    }
)
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "conversation_id")
    private Long conversationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Product item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        validateConversation();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
        validateConversation();
    }

    private void validateConversation() {

        if (item == null) {
            throw new IllegalArgumentException(
                "Product is required for a conversation."
            );
        }

        if (owner == null) {
            throw new IllegalArgumentException(
                "Owner is required for a conversation."
            );
        }

        if (borrower == null) {
            throw new IllegalArgumentException(
                "Borrower is required for a conversation."
            );
        }
    }

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Product getItem() { return item; }
    public void setItem(Product item) { this.item = item; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }

    public User getBorrower() { return borrower; }
    public void setBorrower(User borrower) { this.borrower = borrower; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
