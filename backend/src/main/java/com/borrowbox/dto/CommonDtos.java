package com.borrowbox.dto;

import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.DisputeStatus;
import com.borrowbox.enums.NotificationType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class CommonDtos {

    private CommonDtos() {}

    public static class NotificationDto {
        private Long notificationId;
        private String title;
        private String message;
        private NotificationType notificationType;
        private boolean isRead;
        private Long referenceId;
        private Instant createdAt;

        public Long getNotificationId() { return notificationId; }
        public void setNotificationId(Long notificationId) { this.notificationId = notificationId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public NotificationType getNotificationType() { return notificationType; }
        public void setNotificationType(NotificationType notificationType) { this.notificationType = notificationType; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public Long getReferenceId() { return referenceId; }
        public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateReviewRequest {
        @NotNull(message = "Booking ID is required")
        private Long bookingId;

        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        private Integer rating;

        @Size(max = 1000, message = "Comment cannot exceed 1000 characters")
        private String comment;

        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class ReviewDto {
        private Long reviewId;
        private Long bookingId;
        private Long itemId;
        private String productTitle;
        private Long reviewerId;
        private String reviewerName;
        private String reviewerImage;
        private Long reviewedUserId;
        private String reviewedUserName;
        private Integer rating;
        private String comment;
        private Instant createdAt;

        public Long getReviewId() { return reviewId; }
        public void setReviewId(Long reviewId) { this.reviewId = reviewId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public String getProductTitle() { return productTitle; }
        public void setProductTitle(String productTitle) { this.productTitle = productTitle; }
        public Long getReviewerId() { return reviewerId; }
        public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
        public String getReviewerImage() { return reviewerImage; }
        public void setReviewerImage(String reviewerImage) { this.reviewerImage = reviewerImage; }
        public Long getReviewedUserId() { return reviewedUserId; }
        public void setReviewedUserId(Long reviewedUserId) { this.reviewedUserId = reviewedUserId; }
        public String getReviewedUserName() { return reviewedUserName; }
        public void setReviewedUserName(String reviewedUserName) { this.reviewedUserName = reviewedUserName; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class UserReviewsResponse {
        private UserDtos.PublicUserDto user;
        private Double averageRating;
        private Long totalReviews;
        private List<ReviewDto> reviews;

        public UserDtos.PublicUserDto getUser() { return user; }
        public void setUser(UserDtos.PublicUserDto user) { this.user = user; }
        public Double getAverageRating() { return averageRating; }
        public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
        public Long getTotalReviews() { return totalReviews; }
        public void setTotalReviews(Long totalReviews) { this.totalReviews = totalReviews; }
        public List<ReviewDto> getReviews() { return reviews; }
        public void setReviews(List<ReviewDto> reviews) { this.reviews = reviews; }
    }

    public static class CreateDisputeRequest {
        @NotNull(message = "Booking ID is required")
        private Long bookingId;

        @NotBlank(message = "Reason is required")
        @Size(max = 160)
        private String reason;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 3000)
        private String description;

        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class UpdateDisputeRequest {
        @NotNull(message = "Dispute status is required")
        private DisputeStatus disputeStatus;

        @Size(max = 1000)
        private String adminRemarks;

        @Size(max = 1000)
        private String resolutionNotes;

        @DecimalMin(value = "0.00")
        private BigDecimal refundAdjustment;

        public DisputeStatus getDisputeStatus() { return disputeStatus; }
        public void setDisputeStatus(DisputeStatus disputeStatus) { this.disputeStatus = disputeStatus; }
        public String getAdminRemarks() { return adminRemarks; }
        public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
        public String getResolutionNotes() { return resolutionNotes; }
        public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
        public BigDecimal getRefundAdjustment() { return refundAdjustment; }
        public void setRefundAdjustment(BigDecimal refundAdjustment) { this.refundAdjustment = refundAdjustment; }
    }

    public static class DisputeEvidenceDto {
        private Long evidenceId;
        private String uploadedByName;
        private String fileUrl;
        private String caption;
        private Instant uploadedAt;

        public Long getEvidenceId() { return evidenceId; }
        public void setEvidenceId(Long evidenceId) { this.evidenceId = evidenceId; }
        public String getUploadedByName() { return uploadedByName; }
        public void setUploadedByName(String uploadedByName) { this.uploadedByName = uploadedByName; }
        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
        public String getCaption() { return caption; }
        public void setCaption(String caption) { this.caption = caption; }
        public Instant getUploadedAt() { return uploadedAt; }
        public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
    }

    public static class DisputeDto {
        private Long disputeId;
        private Long bookingId;
        private String productTitle;
        private Long raisedById;
        private String raisedByName;
        private String ownerName;
        private String borrowerName;
        private String reason;
        private String description;
        private String evidenceImage;
        private List<DisputeEvidenceDto> evidenceList;
        private DisputeStatus disputeStatus;
        private String adminRemarks;
        private String resolutionNotes;
        private BigDecimal refundAdjustment;
        private Instant createdAt;
        private Instant resolvedAt;

        public Long getDisputeId() { return disputeId; }
        public void setDisputeId(Long disputeId) { this.disputeId = disputeId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getProductTitle() { return productTitle; }
        public void setProductTitle(String productTitle) { this.productTitle = productTitle; }
        public Long getRaisedById() { return raisedById; }
        public void setRaisedById(Long raisedById) { this.raisedById = raisedById; }
        public String getRaisedByName() { return raisedByName; }
        public void setRaisedByName(String raisedByName) { this.raisedByName = raisedByName; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getBorrowerName() { return borrowerName; }
        public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getEvidenceImage() { return evidenceImage; }
        public void setEvidenceImage(String evidenceImage) { this.evidenceImage = evidenceImage; }
        public List<DisputeEvidenceDto> getEvidenceList() { return evidenceList; }
        public void setEvidenceList(List<DisputeEvidenceDto> evidenceList) { this.evidenceList = evidenceList; }
        public DisputeStatus getDisputeStatus() { return disputeStatus; }
        public void setDisputeStatus(DisputeStatus disputeStatus) { this.disputeStatus = disputeStatus; }
        public String getAdminRemarks() { return adminRemarks; }
        public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
        public String getResolutionNotes() { return resolutionNotes; }
        public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
        public BigDecimal getRefundAdjustment() { return refundAdjustment; }
        public void setRefundAdjustment(BigDecimal refundAdjustment) { this.refundAdjustment = refundAdjustment; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    }

    public static class LocationDto {
        private Long locationId;
        private String city;
        private String area;
        private String pincode;
        private BigDecimal latitude;
        private BigDecimal longitude;

        public Long getLocationId() { return locationId; }
        public void setLocationId(Long locationId) { this.locationId = locationId; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
        public String getPincode() { return pincode; }
        public void setPincode(String pincode) { this.pincode = pincode; }
        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    }

    public static class CreateConversationRequest {
        @NotNull(message = "Item ID is required")
        private Long itemId;

        private Long bookingId;

        @Size(max = 2000)
        private String initialMessage;

        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getInitialMessage() { return initialMessage; }
        public void setInitialMessage(String initialMessage) { this.initialMessage = initialMessage; }
    }

    public static class SendMessageRequest {
        @NotBlank(message = "Message cannot be empty")
        @Size(max = 2000)
        private String content;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class ConversationDto {
        private Long conversationId;
        private Long itemId;
        private String itemTitle;
        private String itemImageUrl;
        private Long bookingId;
        private UserDtos.PublicUserDto owner;
        private UserDtos.PublicUserDto borrower;
        private String lastMessage;
        private Instant lastMessageAt;
        private long unreadCount;
        private Instant updatedAt;

        public Long getConversationId() { return conversationId; }
        public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public String getItemTitle() { return itemTitle; }
        public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
        public String getItemImageUrl() { return itemImageUrl; }
        public void setItemImageUrl(String itemImageUrl) { this.itemImageUrl = itemImageUrl; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public UserDtos.PublicUserDto getOwner() { return owner; }
        public void setOwner(UserDtos.PublicUserDto owner) { this.owner = owner; }
        public UserDtos.PublicUserDto getBorrower() { return borrower; }
        public void setBorrower(UserDtos.PublicUserDto borrower) { this.borrower = borrower; }
        public String getLastMessage() { return lastMessage; }
        public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
        public Instant getLastMessageAt() { return lastMessageAt; }
        public void setLastMessageAt(Instant lastMessageAt) { this.lastMessageAt = lastMessageAt; }
        public long getUnreadCount() { return unreadCount; }
        public void setUnreadCount(long unreadCount) { this.unreadCount = unreadCount; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class MessageDto {
        private Long messageId;
        private Long conversationId;
        private Long senderId;
        private String senderName;
        private String content;
        private boolean isRead;
        private Instant createdAt;

        public Long getMessageId() { return messageId; }
        public void setMessageId(Long messageId) { this.messageId = messageId; }
        public Long getConversationId() { return conversationId; }
        public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class AuditLogDto {
        private Long logId;
        private Long actorId;
        private String actorEmail;
        private String action;
        private String targetType;
        private Long targetId;
        private String details;
        private Instant createdAt;

        public Long getLogId() { return logId; }
        public void setLogId(Long logId) { this.logId = logId; }
        public Long getActorId() { return actorId; }
        public void setActorId(Long actorId) { this.actorId = actorId; }
        public String getActorEmail() { return actorEmail; }
        public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getTargetType() { return targetType; }
        public void setTargetType(String targetType) { this.targetType = targetType; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class UpdateUserStatusRequest {
        @NotNull(message = "Account status is required")
        private AccountStatus accountStatus;

        public AccountStatus getAccountStatus() { return accountStatus; }
        public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
    }

    public static class AdminDashboardDto {
        private long totalUsers;
        private long totalProducts;
        private long activeProducts;
        private long pendingApprovals;
        private long totalBookings;
        private long pendingRequests;
        private long activeRentals;
        private long completedBookings;
        private long openDisputes;
        private BigDecimal totalRentalVolume;
        private BigDecimal totalPlatformFees;
        private BigDecimal totalDepositsHeld;

        public long getTotalUsers() { return totalUsers; }
        public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
        public long getTotalProducts() { return totalProducts; }
        public void setTotalProducts(long totalProducts) { this.totalProducts = totalProducts; }
        public long getActiveProducts() { return activeProducts; }
        public void setActiveProducts(long activeProducts) { this.activeProducts = activeProducts; }
        public long getPendingApprovals() { return pendingApprovals; }
        public void setPendingApprovals(long pendingApprovals) { this.pendingApprovals = pendingApprovals; }
        public long getTotalBookings() { return totalBookings; }
        public void setTotalBookings(long totalBookings) { this.totalBookings = totalBookings; }
        public long getPendingRequests() { return pendingRequests; }
        public void setPendingRequests(long pendingRequests) { this.pendingRequests = pendingRequests; }
        public long getActiveRentals() { return activeRentals; }
        public void setActiveRentals(long activeRentals) { this.activeRentals = activeRentals; }
        public long getCompletedBookings() { return completedBookings; }
        public void setCompletedBookings(long completedBookings) { this.completedBookings = completedBookings; }
        public long getOpenDisputes() { return openDisputes; }
        public void setOpenDisputes(long openDisputes) { this.openDisputes = openDisputes; }
        public BigDecimal getTotalRentalVolume() { return totalRentalVolume; }
        public void setTotalRentalVolume(BigDecimal totalRentalVolume) { this.totalRentalVolume = totalRentalVolume; }
        public BigDecimal getTotalPlatformFees() { return totalPlatformFees; }
        public void setTotalPlatformFees(BigDecimal totalPlatformFees) { this.totalPlatformFees = totalPlatformFees; }
        public BigDecimal getTotalDepositsHeld() { return totalDepositsHeld; }
        public void setTotalDepositsHeld(BigDecimal totalDepositsHeld) { this.totalDepositsHeld = totalDepositsHeld; }
    }

    public static class AdminFinanceOverviewDto {
        private BigDecimal totalRentalVolume;
        private BigDecimal totalPlatformFees;
        private BigDecimal depositsHeld;
        private BigDecimal depositsRefunded;
        private List<BookingDtos.PaymentTransactionDto> recentPayments;
        private List<BookingDtos.DepositTransactionDto> recentDeposits;

        public BigDecimal getTotalRentalVolume() { return totalRentalVolume; }
        public void setTotalRentalVolume(BigDecimal totalRentalVolume) { this.totalRentalVolume = totalRentalVolume; }
        public BigDecimal getTotalPlatformFees() { return totalPlatformFees; }
        public void setTotalPlatformFees(BigDecimal totalPlatformFees) { this.totalPlatformFees = totalPlatformFees; }
        public BigDecimal getDepositsHeld() { return depositsHeld; }
        public void setDepositsHeld(BigDecimal depositsHeld) { this.depositsHeld = depositsHeld; }
        public BigDecimal getDepositsRefunded() { return depositsRefunded; }
        public void setDepositsRefunded(BigDecimal depositsRefunded) { this.depositsRefunded = depositsRefunded; }
        public List<BookingDtos.PaymentTransactionDto> getRecentPayments() { return recentPayments; }
        public void setRecentPayments(List<BookingDtos.PaymentTransactionDto> recentPayments) { this.recentPayments = recentPayments; }
        public List<BookingDtos.DepositTransactionDto> getRecentDeposits() { return recentDeposits; }
        public void setRecentDeposits(List<BookingDtos.DepositTransactionDto> recentDeposits) { this.recentDeposits = recentDeposits; }
    }

    public static class AdminReportsDto {
        private Map<String, Long> userStats;
        private Map<String, Long> productStats;
        private Map<String, Long> bookingStats;
        private Map<String, Long> categoryStats;

        public Map<String, Long> getUserStats() { return userStats; }
        public void setUserStats(Map<String, Long> userStats) { this.userStats = userStats; }
        public Map<String, Long> getProductStats() { return productStats; }
        public void setProductStats(Map<String, Long> productStats) { this.productStats = productStats; }
        public Map<String, Long> getBookingStats() { return bookingStats; }
        public void setBookingStats(Map<String, Long> bookingStats) { this.bookingStats = bookingStats; }
        public Map<String, Long> getCategoryStats() { return categoryStats; }
        public void setCategoryStats(Map<String, Long> categoryStats) { this.categoryStats = categoryStats; }
    }
}
