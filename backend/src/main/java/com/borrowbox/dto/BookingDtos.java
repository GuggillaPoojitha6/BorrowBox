package com.borrowbox.dto;

import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.PricingPeriod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class BookingDtos {

    private BookingDtos() {}

    public static class CreateBookingRequest {
        @NotNull(message = "Item ID is required")
        private Long productId;

        @NotNull(message = "Check-in date is required")
        private LocalDate startDate;

        @NotNull(message = "Checkout date is required")
        private LocalDate endDate;

        @Size(max = 500, message = "Message cannot exceed 500 characters")
        private String borrowerMessage;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public String getBorrowerMessage() { return borrowerMessage; }
        public void setBorrowerMessage(String borrowerMessage) { this.borrowerMessage = borrowerMessage; }
    }

    public static class ConfirmPaymentRequest {
        @Size(max = 50)
        private String paymentMethod = "SIMULATED_UPI";

        @Size(max = 500)
        private String notes;

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class PickupConditionRequest {
        @NotBlank(message = "Condition notes are required")
        @Size(max = 1000)
        private String conditionNotes;

        @Size(max = 1500)
        private String photoUrls;

        public String getConditionNotes() { return conditionNotes; }
        public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
        public String getPhotoUrls() { return photoUrls; }
        public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
    }

    public static class ReturnRequestDto {
        @Size(max = 500)
        private String notes;

        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class VerifyReturnRequest {
        @NotBlank(message = "Return inspection notes are required")
        @Size(max = 1000)
        private String conditionNotes;

        private boolean damageFound = false;

        @DecimalMin(value = "0.00", message = "Deduction cannot be negative")
        private BigDecimal deductionAmount = BigDecimal.ZERO;

        @Size(max = 1500)
        private String photoUrls;

        public String getConditionNotes() { return conditionNotes; }
        public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
        public boolean isDamageFound() { return damageFound; }
        public void setDamageFound(boolean damageFound) { this.damageFound = damageFound; }
        public BigDecimal getDeductionAmount() { return deductionAmount; }
        public void setDeductionAmount(BigDecimal deductionAmount) { this.deductionAmount = deductionAmount; }
        public String getPhotoUrls() { return photoUrls; }
        public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
    }

    public static class PaymentTransactionDto {
        private Long transactionId;
        private Long bookingId;
        private String itemTitle;
        private String payerName;
        private String payeeName;
        private BigDecimal rentalAmount;
        private BigDecimal platformFee;
        private BigDecimal securityDeposit;
        private BigDecimal totalAmount;
        private String paymentMethod;
        private PaymentStatus paymentStatus;
        private String transactionReference;
        private boolean simulated;
        private String notes;
        private Instant transactionDate;

        public Long getTransactionId() { return transactionId; }
        public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getItemTitle() { return itemTitle; }
        public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
        public String getPayerName() { return payerName; }
        public void setPayerName(String payerName) { this.payerName = payerName; }
        public String getPayeeName() { return payeeName; }
        public void setPayeeName(String payeeName) { this.payeeName = payeeName; }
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
        public void setSimulated(boolean simulated) { this.simulated = simulated; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public Instant getTransactionDate() { return transactionDate; }
        public void setTransactionDate(Instant transactionDate) { this.transactionDate = transactionDate; }
    }

    public static class DepositTransactionDto {
        private Long depositId;
        private Long bookingId;
        private String itemTitle;
        private String borrowerName;
        private String ownerName;
        private BigDecimal depositAmount;
        private BigDecimal deductedAmount;
        private BigDecimal refundedAmount;
        private DepositRefundStatus refundStatus;
        private String reason;
        private String transactionReference;
        private Instant processedAt;
        private Instant createdAt;

        public Long getDepositId() { return depositId; }
        public void setDepositId(Long depositId) { this.depositId = depositId; }
        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public String getItemTitle() { return itemTitle; }
        public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
        public String getBorrowerName() { return borrowerName; }
        public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public BigDecimal getDepositAmount() { return depositAmount; }
        public void setDepositAmount(BigDecimal depositAmount) { this.depositAmount = depositAmount; }
        public BigDecimal getDeductedAmount() { return deductedAmount; }
        public void setDeductedAmount(BigDecimal deductedAmount) { this.deductedAmount = deductedAmount; }
        public BigDecimal getRefundedAmount() { return refundedAmount; }
        public void setRefundedAmount(BigDecimal refundedAmount) { this.refundedAmount = refundedAmount; }
        public DepositRefundStatus getRefundStatus() { return refundStatus; }
        public void setRefundStatus(DepositRefundStatus refundStatus) { this.refundStatus = refundStatus; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getTransactionReference() { return transactionReference; }
        public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
        public Instant getProcessedAt() { return processedAt; }
        public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class StatusHistoryDto {
        private String fromStatus;
        private String toStatus;
        private String changedByName;
        private String notes;
        private Instant changedAt;

        public String getFromStatus() { return fromStatus; }
        public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
        public String getToStatus() { return toStatus; }
        public void setToStatus(String toStatus) { this.toStatus = toStatus; }
        public String getChangedByName() { return changedByName; }
        public void setChangedByName(String changedByName) { this.changedByName = changedByName; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public Instant getChangedAt() { return changedAt; }
        public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
    }

    public static class ConditionReportDto {
        private Long reportId;
        private String recordedByName;
        private String conditionNotes;
        private boolean damageFound;
        private BigDecimal deductionAmount;
        private String photoUrls;
        private Instant timestamp;

        public Long getReportId() { return reportId; }
        public void setReportId(Long reportId) { this.reportId = reportId; }
        public String getRecordedByName() { return recordedByName; }
        public void setRecordedByName(String recordedByName) { this.recordedByName = recordedByName; }
        public String getConditionNotes() { return conditionNotes; }
        public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
        public boolean isDamageFound() { return damageFound; }
        public void setDamageFound(boolean damageFound) { this.damageFound = damageFound; }
        public BigDecimal getDeductionAmount() { return deductionAmount; }
        public void setDeductionAmount(BigDecimal deductionAmount) { this.deductionAmount = deductionAmount; }
        public String getPhotoUrls() { return photoUrls; }
        public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    }

    public static class BookingDto {
        private Long bookingId;
        private Long productId;
        private String productTitle;
        private String productImageUrl;
        private String productCity;
        private String productArea;
        private String pickupAddress;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private boolean pickupDetailsVisible;
        private UserDtos.PublicUserDto owner;
        private UserDtos.PublicUserDto borrower;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer rentalDays;
        private PricingPeriod pricingPeriod;
        private BigDecimal unitPrice;
        private BigDecimal dailyRent;
        private BigDecimal rentalAmount;
        private BigDecimal platformFee;
        private BigDecimal securityDeposit;
        private BigDecimal totalRent;
        private BigDecimal totalAmount;
        private String borrowerMessage;
        private BookingStatus bookingStatus;
        private String pickupCode;
        private PaymentTransactionDto payment;
        private DepositTransactionDto deposit;
        private ConditionReportDto pickupReport;
        private ConditionReportDto returnReport;
        private List<StatusHistoryDto> statusHistory;
        private Instant requestedAt;
        private Instant updatedAt;
        private boolean reviewedByCurrentUser;

        public Long getBookingId() { return bookingId; }
        public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductTitle() { return productTitle; }
        public void setProductTitle(String productTitle) { this.productTitle = productTitle; }
        public String getProductImageUrl() { return productImageUrl; }
        public void setProductImageUrl(String productImageUrl) { this.productImageUrl = productImageUrl; }
        public String getProductCity() { return productCity; }
        public void setProductCity(String productCity) { this.productCity = productCity; }
        public String getProductArea() { return productArea; }
        public void setProductArea(String productArea) { this.productArea = productArea; }
        public String getPickupAddress() { return pickupAddress; }
        public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
        public boolean isPickupDetailsVisible() { return pickupDetailsVisible; }
        public void setPickupDetailsVisible(boolean pickupDetailsVisible) { this.pickupDetailsVisible = pickupDetailsVisible; }
        public UserDtos.PublicUserDto getOwner() { return owner; }
        public void setOwner(UserDtos.PublicUserDto owner) { this.owner = owner; }
        public UserDtos.PublicUserDto getBorrower() { return borrower; }
        public void setBorrower(UserDtos.PublicUserDto borrower) { this.borrower = borrower; }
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
        public PaymentTransactionDto getPayment() { return payment; }
        public void setPayment(PaymentTransactionDto payment) { this.payment = payment; }
        public DepositTransactionDto getDeposit() { return deposit; }
        public void setDeposit(DepositTransactionDto deposit) { this.deposit = deposit; }
        public ConditionReportDto getPickupReport() { return pickupReport; }
        public void setPickupReport(ConditionReportDto pickupReport) { this.pickupReport = pickupReport; }
        public ConditionReportDto getReturnReport() { return returnReport; }
        public void setReturnReport(ConditionReportDto returnReport) { this.returnReport = returnReport; }
        public List<StatusHistoryDto> getStatusHistory() { return statusHistory; }
        public void setStatusHistory(List<StatusHistoryDto> statusHistory) { this.statusHistory = statusHistory; }
        public Instant getRequestedAt() { return requestedAt; }
        public void setRequestedAt(Instant requestedAt) { this.requestedAt = requestedAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
        public boolean isReviewedByCurrentUser() { return reviewedByCurrentUser; }
        public void setReviewedByCurrentUser(boolean reviewedByCurrentUser) { this.reviewedByCurrentUser = reviewedByCurrentUser; }
    }
}
