package com.borrowbox.dto;

import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.enums.ProductCondition;
import com.borrowbox.enums.ProductStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class ProductDtos {

    private ProductDtos() {}

    public static class ProductRequest {
        @NotBlank(message = "Product title is required")
        @Size(min = 3, max = 160, message = "Title must be between 3 and 160 characters")
        private String title;

        @NotNull(message = "Category is required")
        private Long categoryId;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000, message = "Description must be at least 10 characters")
        private String description;

        @Size(max = 600)
        private String highlights;

        @NotNull(message = "Rental price is required")
        @DecimalMin(value = "1.00", message = "Rental price must be at least 1")
        private BigDecimal dailyRent;

        private BigDecimal weeklyRent;

        private PricingPeriod pricingPeriod = PricingPeriod.DAY;

        @DecimalMin(value = "0.00", message = "Security deposit cannot be negative")
        private BigDecimal securityDeposit = BigDecimal.ZERO;

        @NotNull(message = "Product condition is required")
        private ProductCondition condition;

        @NotBlank(message = "City is required")
        @Size(max = 100)
        private String city;

        @NotBlank(message = "Area or neighbourhood is required")
        @Size(max = 150)
        private String area;

        @Size(max = 255)
        private String pickupAddress;

        private BigDecimal latitude;
        private BigDecimal longitude;
        private boolean instantBooking = false;
        private ProductStatus status = ProductStatus.ACTIVE;

        private LocalDate availableFrom;
        private LocalDate availableUntil;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getHighlights() { return highlights; }
        public void setHighlights(String highlights) { this.highlights = highlights; }
        public BigDecimal getDailyRent() { return dailyRent; }
        public void setDailyRent(BigDecimal dailyRent) { this.dailyRent = dailyRent; }
        public BigDecimal getWeeklyRent() { return weeklyRent; }
        public void setWeeklyRent(BigDecimal weeklyRent) { this.weeklyRent = weeklyRent; }
        public PricingPeriod getPricingPeriod() { return pricingPeriod; }
        public void setPricingPeriod(PricingPeriod pricingPeriod) { this.pricingPeriod = pricingPeriod; }
        public BigDecimal getSecurityDeposit() { return securityDeposit; }
        public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
        public ProductCondition getCondition() { return condition; }
        public void setCondition(ProductCondition condition) { this.condition = condition; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
        public String getPickupAddress() { return pickupAddress; }
        public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
        public boolean isInstantBooking() { return instantBooking; }
        public void setInstantBooking(boolean instantBooking) { this.instantBooking = instantBooking; }
        public ProductStatus getStatus() { return status; }
        public void setStatus(ProductStatus status) { this.status = status; }
        public LocalDate getAvailableFrom() { return availableFrom; }
        public void setAvailableFrom(LocalDate availableFrom) { this.availableFrom = availableFrom; }
        public LocalDate getAvailableUntil() { return availableUntil; }
        public void setAvailableUntil(LocalDate availableUntil) { this.availableUntil = availableUntil; }
    }

    public static class ProductStatusRequest {
        @NotNull(message = "Status is required")
        private ProductStatus status;

        public ProductStatus getStatus() { return status; }
        public void setStatus(ProductStatus status) { this.status = status; }
    }

    public static class ApprovalStatusRequest {
        @NotNull(message = "Approval status is required")
        private ApprovalStatus approvalStatus;

        public ApprovalStatus getApprovalStatus() { return approvalStatus; }
        public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    }

    public static class ProductImageDto {
        private Long imageId;
        private String imageUrl;
        private boolean isPrimary;

        public Long getImageId() { return imageId; }
        public void setImageId(Long imageId) { this.imageId = imageId; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public boolean isPrimary() { return isPrimary; }
        public void setPrimary(boolean primary) { isPrimary = primary; }
    }

    public static class AvailabilityRangeDto {
        private Long availabilityId;

        @NotNull(message = "Start date is required")
        private LocalDate startDate;

        @NotNull(message = "End date is required")
        private LocalDate endDate;

        private boolean available = true;

        public Long getAvailabilityId() { return availabilityId; }
        public void setAvailabilityId(Long availabilityId) { this.availabilityId = availabilityId; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }

    public static class AvailabilityUpdateRequest {
        @Valid
        @NotNull(message = "Ranges list is required")
        private List<AvailabilityRangeDto> ranges = new ArrayList<>();

        public List<AvailabilityRangeDto> getRanges() { return ranges; }
        public void setRanges(List<AvailabilityRangeDto> ranges) { this.ranges = ranges; }
    }

    public static class AvailabilityOverviewDto {
        private Long productId;
        private ProductStatus productStatus;
        private List<AvailabilityRangeDto> ownerWindows;
        private List<BookedRangeDto> bookedRanges;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public ProductStatus getProductStatus() { return productStatus; }
        public void setProductStatus(ProductStatus productStatus) { this.productStatus = productStatus; }
        public List<AvailabilityRangeDto> getOwnerWindows() { return ownerWindows; }
        public void setOwnerWindows(List<AvailabilityRangeDto> ownerWindows) { this.ownerWindows = ownerWindows; }
        public List<BookedRangeDto> getBookedRanges() { return bookedRanges; }
        public void setBookedRanges(List<BookedRangeDto> bookedRanges) { this.bookedRanges = bookedRanges; }
    }

    public static class BookedRangeDto {
        private LocalDate startDate;
        private LocalDate endDate;

        public BookedRangeDto() {}

        public BookedRangeDto(LocalDate startDate, LocalDate endDate) {
            this.startDate = startDate;
            this.endDate = endDate;
        }

        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    }

    public static class AvailabilityCheckResponse {
        private boolean available;
        private String reason;
        private int rentalDays;
        private PricingPeriod pricingPeriod;
        private int billingUnits;
        private BigDecimal unitPrice;
        private BigDecimal dailyRent;
        private BigDecimal rentalAmount;
        private BigDecimal platformFee;
        private BigDecimal securityDeposit;
        private BigDecimal totalRent;
        private BigDecimal totalAmount;

        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public int getRentalDays() { return rentalDays; }
        public void setRentalDays(int rentalDays) { this.rentalDays = rentalDays; }
        public PricingPeriod getPricingPeriod() { return pricingPeriod; }
        public void setPricingPeriod(PricingPeriod pricingPeriod) { this.pricingPeriod = pricingPeriod; }
        public int getBillingUnits() { return billingUnits; }
        public void setBillingUnits(int billingUnits) { this.billingUnits = billingUnits; }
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
    }

    public static class ProductDto {
        private Long productId;
        private String title;
        private String description;
        private List<String> highlightsList;
        private BigDecimal dailyRent;
        private BigDecimal weeklyRent;
        private PricingPeriod pricingPeriod;
        private BigDecimal displayPrice;
        private BigDecimal securityDeposit;
        private ProductCondition condition;
        private String city;
        private String area;
        private String pickupAddress;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private boolean exactLocationVisible;
        private boolean instantBooking;
        private ApprovalStatus approvalStatus;
        private ProductStatus status;
        private CategoryDtos.CategoryDto category;
        private UserDtos.PublicUserDto owner;
        private List<ProductImageDto> images;
        private List<AvailabilityRangeDto> availabilities;
        private Double averageRating;
        private Long reviewCount;
        private boolean favourite;
        private Instant createdAt;
        private Instant updatedAt;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getHighlightsList() { return highlightsList; }
        public void setHighlightsList(List<String> highlightsList) { this.highlightsList = highlightsList; }
        public BigDecimal getDailyRent() { return dailyRent; }
        public void setDailyRent(BigDecimal dailyRent) { this.dailyRent = dailyRent; }
        public BigDecimal getWeeklyRent() { return weeklyRent; }
        public void setWeeklyRent(BigDecimal weeklyRent) { this.weeklyRent = weeklyRent; }
        public PricingPeriod getPricingPeriod() { return pricingPeriod; }
        public void setPricingPeriod(PricingPeriod pricingPeriod) { this.pricingPeriod = pricingPeriod; }
        public BigDecimal getDisplayPrice() { return displayPrice; }
        public void setDisplayPrice(BigDecimal displayPrice) { this.displayPrice = displayPrice; }
        public BigDecimal getSecurityDeposit() { return securityDeposit; }
        public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
        public ProductCondition getCondition() { return condition; }
        public void setCondition(ProductCondition condition) { this.condition = condition; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
        public String getPickupAddress() { return pickupAddress; }
        public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
        public boolean isExactLocationVisible() { return exactLocationVisible; }
        public void setExactLocationVisible(boolean exactLocationVisible) { this.exactLocationVisible = exactLocationVisible; }
        public boolean isInstantBooking() { return instantBooking; }
        public void setInstantBooking(boolean instantBooking) { this.instantBooking = instantBooking; }
        public ApprovalStatus getApprovalStatus() { return approvalStatus; }
        public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
        public ProductStatus getStatus() { return status; }
        public void setStatus(ProductStatus status) { this.status = status; }
        public CategoryDtos.CategoryDto getCategory() { return category; }
        public void setCategory(CategoryDtos.CategoryDto category) { this.category = category; }
        public UserDtos.PublicUserDto getOwner() { return owner; }
        public void setOwner(UserDtos.PublicUserDto owner) { this.owner = owner; }
        public List<ProductImageDto> getImages() { return images; }
        public void setImages(List<ProductImageDto> images) { this.images = images; }
        public List<AvailabilityRangeDto> getAvailabilities() { return availabilities; }
        public void setAvailabilities(List<AvailabilityRangeDto> availabilities) { this.availabilities = availabilities; }
        public Double getAverageRating() { return averageRating; }
        public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
        public Long getReviewCount() { return reviewCount; }
        public void setReviewCount(Long reviewCount) { this.reviewCount = reviewCount; }
        public boolean isFavourite() { return favourite; }
        public void setFavourite(boolean favourite) { this.favourite = favourite; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class PagedResponse<T> {
        private List<T> items;
        private int page;
        private int size;
        private long totalElements;
        private int totalPages;
        private boolean hasNext;

        public PagedResponse() {}

        public PagedResponse(List<T> items, int page, int size, long totalElements, int totalPages, boolean hasNext) {
            this.items = items;
            this.page = page;
            this.size = size;
            this.totalElements = totalElements;
            this.totalPages = totalPages;
            this.hasNext = hasNext;
        }

        public List<T> getItems() { return items; }
        public void setItems(List<T> items) { this.items = items; }
        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }
        public int getSize() { return size; }
        public void setSize(int size) { this.size = size; }
        public long getTotalElements() { return totalElements; }
        public void setTotalElements(long totalElements) { this.totalElements = totalElements; }
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
        public boolean isHasNext() { return hasNext; }
        public void setHasNext(boolean hasNext) { this.hasNext = hasNext; }
    }

    public static class OwnerDashboardDto {
        private long totalListings;
        private long activeListings;
        private long pausedListings;
        private long draftListings;
        private long pendingBookingRequests;
        private long approvedBookings;
        private long exchangeReportsAwaitingAck;
        private long confirmedBookings;
        private long activeRentals;
        private long pendingReturns;
        private long completedRentals;
        private long openDisputes;
        private BigDecimal totalEarnings;
        private List<BookingDtos.BookingDto> recentActivity;

        public long getTotalListings() { return totalListings; }
        public void setTotalListings(long totalListings) { this.totalListings = totalListings; }
        public long getActiveListings() { return activeListings; }
        public void setActiveListings(long activeListings) { this.activeListings = activeListings; }
        public long getPausedListings() { return pausedListings; }
        public void setPausedListings(long pausedListings) { this.pausedListings = pausedListings; }
        public long getDraftListings() { return draftListings; }
        public void setDraftListings(long draftListings) { this.draftListings = draftListings; }
        public long getPendingBookingRequests() { return pendingBookingRequests; }
        public void setPendingBookingRequests(long pendingBookingRequests) { this.pendingBookingRequests = pendingBookingRequests; }
        public long getApprovedBookings() { return approvedBookings; }
        public void setApprovedBookings(long approvedBookings) { this.approvedBookings = approvedBookings; }
        public long getExchangeReportsAwaitingAck() { return exchangeReportsAwaitingAck; }
        public void setExchangeReportsAwaitingAck(long exchangeReportsAwaitingAck) { this.exchangeReportsAwaitingAck = exchangeReportsAwaitingAck; }
        public long getConfirmedBookings() { return confirmedBookings; }
        public void setConfirmedBookings(long confirmedBookings) { this.confirmedBookings = confirmedBookings; }
        public long getActiveRentals() { return activeRentals; }
        public void setActiveRentals(long activeRentals) { this.activeRentals = activeRentals; }
        public long getPendingReturns() { return pendingReturns; }
        public void setPendingReturns(long pendingReturns) { this.pendingReturns = pendingReturns; }
        public long getCompletedRentals() { return completedRentals; }
        public void setCompletedRentals(long completedRentals) { this.completedRentals = completedRentals; }
        public long getOpenDisputes() { return openDisputes; }
        public void setOpenDisputes(long openDisputes) { this.openDisputes = openDisputes; }
        public BigDecimal getTotalEarnings() { return totalEarnings; }
        public void setTotalEarnings(BigDecimal totalEarnings) { this.totalEarnings = totalEarnings; }
        public List<BookingDtos.BookingDto> getRecentActivity() { return recentActivity; }
        public void setRecentActivity(List<BookingDtos.BookingDto> recentActivity) { this.recentActivity = recentActivity; }
    }
}
