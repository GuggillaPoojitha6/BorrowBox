
package com.borrowbox.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.PricingPeriod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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
        @DecimalMin(value = "0.00", message = "Amount reported cannot be negative")
        private BigDecimal amountReported;

        private LocalDate exchangeDate;

        @Size(max = 20)
        private String exchangeTime;

        @Size(max = 300)
        private String exchangeLocation;

        @Size(max = 60)
        private String exchangeType;

        @Size(max = 500)
        private String notes;

        public BigDecimal getAmountReported() { return amountReported; }
        public void setAmountReported(BigDecimal amountReported) { this.amountReported = amountReported; }
        public LocalDate getExchangeDate() { return exchangeDate; }
        public void setExchangeDate(LocalDate exchangeDate) { this.exchangeDate = exchangeDate; }
        public String getExchangeTime() { return exchangeTime; }
        public void setExchangeTime(String exchangeTime) { this.exchangeTime = exchangeTime; }
        public String getExchangeLocation() { return exchangeLocation; }
        public void setExchangeLocation(String exchangeLocation) { this.exchangeLocation = exchangeLocation; }
        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class AcknowledgeExchangeRequest {
        @DecimalMin(value = "0.00", message = "Confirmed amount cannot be negative")
        private BigDecimal confirmedAmount;

        @Size(max = 80)
        private String exchangeReference;

        @Size(max = 500)
        private String notes;

        public BigDecimal getConfirmedAmount() { return confirmedAmount; }
        public void setConfirmedAmount(BigDecimal confirmedAmount) { this.confirmedAmount = confirmedAmount; }
        public String getExchangeReference() { return exchangeReference; }
        public void setExchangeReference(String exchangeReference) { this.exchangeReference = exchangeReference; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class PickupConditionRequest {
        @NotBlank(message = "Condition notes are required")
        @Size(max = 1000)
        private String conditionNotes;

        private LocalDate pickupDate;

        @Size(max = 20)
        private String pickupTime;

        @Size(max = 300)
        private String meetingLocation;

        @Size(max = 20)
        private String pickupCode;

        @Size(max = 1500)
        private String photoUrls;

        public String getConditionNotes() { return conditionNotes; }
        public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
        public LocalDate getPickupDate() { return pickupDate; }
        public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }
        public String getPickupTime() { return pickupTime; }
        public void setPickupTime(String pickupTime) { this.pickupTime = pickupTime; }
        public String getMeetingLocation() { return meetingLocation; }
        public void setMeetingLocation(String meetingLocation) { this.meetingLocation = meetingLocation; }
        public String getPickupCode() { return pickupCode; }
        public void setPickupCode(String pickupCode) { this.pickupCode = pickupCode; }
        public String getPhotoUrls() { return photoUrls; }
        public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
    }

    public static class ConfirmPickupRequest {
        private LocalDate pickupDate;

        @Size(max = 20)
        private String pickupTime;

        @Size(max = 300)
        private String meetingLocation;

        @Size(max = 20)
        private String pickupCode;

        @Size(max = 500)
        private String notes;

        public LocalDate getPickupDate() { return pickupDate; }
        public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }
        public String getPickupTime() { return pickupTime; }
        public void setPickupTime(String pickupTime) { this.pickupTime = pickupTime; }
        public String getMeetingLocation() { return meetingLocation; }
        public void setMeetingLocation(String meetingLocation) { this.meetingLocation = meetingLocation; }
        public String getPickupCode() { return pickupCode; }
        public void setPickupCode(String pickupCode) { this.pickupCode = pickupCode; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class ReturnRequestDto {
        private LocalDate proposedReturnDate;

        @Size(max = 20)
        private String proposedReturnTime;

        @Size(max = 300)
        private String proposedReturnLocation;

        @Size(max = 500)
        private String notes;

        public LocalDate getProposedReturnDate() { return proposedReturnDate; }
        public void setProposedReturnDate(LocalDate proposedReturnDate) { this.proposedReturnDate = proposedReturnDate; }
        public String getProposedReturnTime() { return proposedReturnTime; }
        public void setProposedReturnTime(String proposedReturnTime) { this.proposedReturnTime = proposedReturnTime; }
        public String getProposedReturnLocation() { return proposedReturnLocation; }
        public void setProposedReturnLocation(String proposedReturnLocation) { this.proposedReturnLocation = proposedReturnLocation; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class VerifyReturnRequest {
        @NotBlank(message = "Return inspection notes are required")
        @Size(max = 1000)
        private String conditionNotes;

        @Size(max = 40)
        private String itemCondition;

        private LocalDate returnDate;

        @Size(max = 20)
        private String returnTime;

        @Size(max = 300)
        private String returnLocation;

        private boolean damageFound = false;

        @DecimalMin(value = "0.00", message = "Deduction cannot be negative")
        private BigDecimal deductionAmount = BigDecimal.ZERO;

        @Size(max = 1500)
        private String photoUrls;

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
    }

    public static class SettleDepositRequest {
        @Size(max = 40)
        private String settlementOutcome;

        @DecimalMin(value = "0.00", message = "Refund amount cannot be negative")
        private BigDecimal refundAmount;

        @DecimalMin(value = "0.00", message = "Deduction amount cannot be negative")
        private BigDecimal deductionAmount;

        private LocalDate settlementDate;

        @Size(max = 20)
        private String settlementTime;

        @Size(max = 300)
        private String settlementLocation;

        @Size(max = 500)
        private String reason;

        public String getSettlementOutcome() { return settlementOutcome; }
        public void setSettlementOutcome(String settlementOutcome) { this.settlementOutcome = settlementOutcome; }
        public BigDecimal getRefundAmount() { return refundAmount; }
        public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
        public BigDecimal getDeductionAmount() { return deductionAmount; }
        public void setDeductionAmount(BigDecimal deductionAmount) { this.deductionAmount = deductionAmount; }
        public LocalDate getSettlementDate() { return settlementDate; }
        public void setSettlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; }
        public String getSettlementTime() { return settlementTime; }
        public void setSettlementTime(String settlementTime) { this.settlementTime = settlementTime; }
        public String getSettlementLocation() { return settlementLocation; }
        public void setSettlementLocation(String settlementLocation) { this.settlementLocation = settlementLocation; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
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
        private boolean simulated = false;
        private String notes;
        private BigDecimal amountReported;
        private LocalDate exchangeDate;
        private String exchangeTime;
        private String exchangeLocation;
        private String exchangeType;
        private String reportedByName;
        private Instant reportedAt;
        private BigDecimal confirmedAmount;
        private String ownerAcknowledgementNotes;
        private String acknowledgedByName;
        private Instant acknowledgedAt;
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
        public void setSimulated(boolean simulated) { this.simulated = false; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public BigDecimal getAmountReported() { return amountReported; }
        public void setAmountReported(BigDecimal amountReported) { this.amountReported = amountReported; }
        public LocalDate getExchangeDate() { return exchangeDate; }
        public void setExchangeDate(LocalDate exchangeDate) { this.exchangeDate = exchangeDate; }
        public String getExchangeTime() { return exchangeTime; }
        public void setExchangeTime(String exchangeTime) { this.exchangeTime = exchangeTime; }
        public String getExchangeLocation() { return exchangeLocation; }
        public void setExchangeLocation(String exchangeLocation) { this.exchangeLocation = exchangeLocation; }
        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public String getReportedByName() { return reportedByName; }
        public void setReportedByName(String reportedByName) { this.reportedByName = reportedByName; }
        public Instant getReportedAt() { return reportedAt; }
        public void setReportedAt(Instant reportedAt) { this.reportedAt = reportedAt; }
        public BigDecimal getConfirmedAmount() { return confirmedAmount; }
        public void setConfirmedAmount(BigDecimal confirmedAmount) { this.confirmedAmount = confirmedAmount; }
        public String getOwnerAcknowledgementNotes() { return ownerAcknowledgementNotes; }
        public void setOwnerAcknowledgementNotes(String ownerAcknowledgementNotes) { this.ownerAcknowledgementNotes = ownerAcknowledgementNotes; }
        public String getAcknowledgedByName() { return acknowledgedByName; }
        public void setAcknowledgedByName(String acknowledgedByName) { this.acknowledgedByName = acknowledgedByName; }
        public Instant getAcknowledgedAt() { return acknowledgedAt; }
        public void setAcknowledgedAt(Instant acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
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
        private BigDecimal proposedRefundAmount;
        private BigDecimal proposedDeductionAmount;
        private LocalDate settlementDate;
        private String settlementTime;
        private String settlementLocation;
        private boolean ownerConfirmed;
        private Instant ownerConfirmedAt;
        private boolean borrowerConfirmed;
        private Instant borrowerConfirmedAt;
        private boolean disputed;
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
        public BigDecimal getProposedRefundAmount() { return proposedRefundAmount; }
        public void setProposedRefundAmount(BigDecimal proposedRefundAmount) { this.proposedRefundAmount = proposedRefundAmount; }
        public BigDecimal getProposedDeductionAmount() { return proposedDeductionAmount; }
        public void setProposedDeductionAmount(BigDecimal proposedDeductionAmount) { this.proposedDeductionAmount = proposedDeductionAmount; }
        public LocalDate getSettlementDate() { return settlementDate; }
        public void setSettlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; }
        public String getSettlementTime() { return settlementTime; }
        public void setSettlementTime(String settlementTime) { this.settlementTime = settlementTime; }
        public String getSettlementLocation() { return settlementLocation; }
        public void setSettlementLocation(String settlementLocation) { this.settlementLocation = settlementLocation; }
        public boolean isOwnerConfirmed() { return ownerConfirmed; }
        public void setOwnerConfirmed(boolean ownerConfirmed) { this.ownerConfirmed = ownerConfirmed; }
        public Instant getOwnerConfirmedAt() { return ownerConfirmedAt; }
        public void setOwnerConfirmedAt(Instant ownerConfirmedAt) { this.ownerConfirmedAt = ownerConfirmedAt; }
        public boolean isBorrowerConfirmed() { return borrowerConfirmed; }
        public void setBorrowerConfirmed(boolean borrowerConfirmed) { this.borrowerConfirmed = borrowerConfirmed; }
        public Instant getBorrowerConfirmedAt() { return borrowerConfirmedAt; }
        public void setBorrowerConfirmedAt(Instant borrowerConfirmedAt) { this.borrowerConfirmedAt = borrowerConfirmedAt; }
        public boolean isDisputed() { return disputed; }
        public void setDisputed(boolean disputed) { this.disputed = disputed; }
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
        private String itemCondition;
        private LocalDate eventDate;
        private String eventTime;
        private String eventLocation;
        private boolean ownerConfirmed;
        private Instant ownerConfirmedAt;
        private boolean borrowerConfirmed;
        private Instant borrowerConfirmedAt;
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
        public String getItemCondition() { return itemCondition; }
        public void setItemCondition(String itemCondition) { this.itemCondition = itemCondition; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getEventTime() { return eventTime; }
        public void setEventTime(String eventTime) { this.eventTime = eventTime; }
        public String getEventLocation() { return eventLocation; }
        public void setEventLocation(String eventLocation) { this.eventLocation = eventLocation; }
        public boolean isOwnerConfirmed() { return ownerConfirmed; }
        public void setOwnerConfirmed(boolean ownerConfirmed) { this.ownerConfirmed = ownerConfirmed; }
        public Instant getOwnerConfirmedAt() { return ownerConfirmedAt; }
        public void setOwnerConfirmedAt(Instant ownerConfirmedAt) { this.ownerConfirmedAt = ownerConfirmedAt; }
        public boolean isBorrowerConfirmed() { return borrowerConfirmed; }
        public void setBorrowerConfirmed(boolean borrowerConfirmed) { this.borrowerConfirmed = borrowerConfirmed; }
        public Instant getBorrowerConfirmedAt() { return borrowerConfirmedAt; }
        public void setBorrowerConfirmedAt(Instant borrowerConfirmedAt) { this.borrowerConfirmedAt = borrowerConfirmedAt; }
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
        private LocalDate proposedReturnDate;
        private String proposedReturnTime;
        private String proposedReturnLocation;
        private Instant returnRequestedAt;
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
        public LocalDate getProposedReturnDate() { return proposedReturnDate; }
        public void setProposedReturnDate(LocalDate proposedReturnDate) { this.proposedReturnDate = proposedReturnDate; }
        public String getProposedReturnTime() { return proposedReturnTime; }
        public void setProposedReturnTime(String proposedReturnTime) { this.proposedReturnTime = proposedReturnTime; }
        public String getProposedReturnLocation() { return proposedReturnLocation; }
        public void setProposedReturnLocation(String proposedReturnLocation) { this.proposedReturnLocation = proposedReturnLocation; }
        public Instant getReturnRequestedAt() { return returnRequestedAt; }
        public void setReturnRequestedAt(Instant returnRequestedAt) { this.returnRequestedAt = returnRequestedAt; }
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
