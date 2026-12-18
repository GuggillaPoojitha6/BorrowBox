
package com.borrowbox.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.enums.ProductCondition;
import com.borrowbox.enums.ProductStatus;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
    name = "items",
    indexes = {
        @Index(
            name = "idx_items_owner",
            columnList = "owner_id"
        ),
        @Index(
            name = "idx_items_category_status",
            columnList = "category_id, status, approval_status"
        ),
        @Index(
            name = "idx_items_city_area",
            columnList = "city, area"
        ),
        @Index(
            name = "idx_items_created",
            columnList = "created_at"
        )
    }
)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long productId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "highlights", length = 600)
    private String highlights;

    @Column(name = "daily_rent", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRent;

    @Column(name = "weekly_rent", precision = 10, scale = 2)
    private BigDecimal weeklyRent;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_period", nullable = false, length = 15)
    private PricingPeriod pricingPeriod = PricingPeriod.DAY;

    @Column(name = "security_deposit", precision = 10, scale = 2)
    private BigDecimal securityDeposit = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_condition", nullable = false, length = 40)
    private ProductCondition condition;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "area", nullable = false, length = 150)
    private String area;

    @Column(name = "pickup_address", length = 255)
    private String pickupAddress;

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "instant_booking", nullable = false)
    private boolean instantBooking = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 20)
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
        mappedBy = "product",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    @OrderBy("isPrimary DESC, sortOrder ASC, imageId ASC")
    private List<ProductImage> images = new ArrayList<>();

    @OneToMany(
        mappedBy = "product",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    @OrderBy("startDate ASC")
    private List<Availability> availabilities = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        validateProduct();

        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        if (status == null) {
            status = ProductStatus.ACTIVE;
        }

        if (approvalStatus == null) {
            approvalStatus = ApprovalStatus.PENDING;
        }

        if (pricingPeriod == null) {
            pricingPeriod = PricingPeriod.DAY;
        }

        if (securityDeposit == null) {
            securityDeposit = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        validateProduct();
        updatedAt = Instant.now();
    }

    private void validateProduct() {

        if (owner == null) {
            throw new IllegalStateException("Product owner is required.");
        }

        if (category == null) {
            throw new IllegalStateException("Product category is required.");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalStateException("Product title is required.");
        }

        title = title.trim();

        if (title.length() > 160) {
            throw new IllegalStateException(
                "Product title cannot exceed 160 characters."
            );
        }

        if (description == null || description.isBlank()) {
            throw new IllegalStateException("Product description is required.");
        }

        if (dailyRent == null || dailyRent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                "Daily rent must be greater than zero."
            );
        }

        if (weeklyRent != null
                && weeklyRent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                "Weekly rent must be greater than zero."
            );
        }

        if (securityDeposit != null
                && securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                "Security deposit cannot be negative."
            );
        }

        if (condition == null) {
            throw new IllegalStateException("Product condition is required.");
        }

        if (city == null || city.isBlank()) {
            throw new IllegalStateException("City is required.");
        }

        if (area == null || area.isBlank()) {
            throw new IllegalStateException("Area is required.");
        }

        if (latitude != null
                && (latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0)) {
            throw new IllegalStateException("Invalid latitude.");
        }

        if (longitude != null
                && (longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw new IllegalStateException("Invalid longitude.");
        }

        if (highlights != null) {
            highlights = highlights.trim();
        }

        if (city != null) {
            city = city.trim();
        }

        if (area != null) {
            area = area.trim();
        }

        if (pickupAddress != null) {
            pickupAddress = pickupAddress.trim();
        }
    }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getHighlights() { return highlights; }
    public void setHighlights(String highlights) { this.highlights = highlights; }

    public BigDecimal getDailyRent() { return dailyRent; }
    public void setDailyRent(BigDecimal dailyRent) { this.dailyRent = dailyRent; }

    public BigDecimal getWeeklyRent() { return weeklyRent; }
    public void setWeeklyRent(BigDecimal weeklyRent) { this.weeklyRent = weeklyRent; }

    public PricingPeriod getPricingPeriod() { return pricingPeriod; }
    public void setPricingPeriod(PricingPeriod pricingPeriod) {
        this.pricingPeriod = pricingPeriod;
    }

    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) {
        this.securityDeposit = securityDeposit;
    }

    public ProductCondition getCondition() { return condition; }
    public void setCondition(ProductCondition condition) { this.condition = condition; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public boolean isInstantBooking() { return instantBooking; }
    public void setInstantBooking(boolean instantBooking) {
        this.instantBooking = instantBooking;
    }

    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public ProductStatus getStatus() { return status; }
    public void setStatus(ProductStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public List<ProductImage> getImages() { return images; }
    public void setImages(List<ProductImage> images) { this.images = images; }

    public List<Availability> getAvailabilities() { return availabilities; }
    public void setAvailabilities(List<Availability> availabilities) {
        this.availabilities = availabilities;
    }
}
