package com.borrowbox.service;

import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Availability;
import com.borrowbox.entity.Booking;
import com.borrowbox.entity.Product;
import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.AvailabilityRepository;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AvailabilityService {

    private final ProductRepository productRepository;
    private final AvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;
    private final BigDecimal platformFeeRate;

    public AvailabilityService(
            ProductRepository productRepository,
            AvailabilityRepository availabilityRepository,
            BookingRepository bookingRepository,
            @Value("${borrowbox.pricing.platform-fee-percent:5.0}") BigDecimal platformFeePercent) {
        this.productRepository = productRepository;
        this.availabilityRepository = availabilityRepository;
        this.bookingRepository = bookingRepository;
        this.platformFeeRate = platformFeePercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
    }

    public ProductDtos.AvailabilityOverviewDto getAvailabilityOverview(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (product.getStatus() == ProductStatus.REMOVED) {
            throw new ResourceNotFoundException("Product not found");
        }

        List<Availability> windows = availabilityRepository.findByProductProductIdOrderByStartDateAsc(productId);
        List<Booking> reserved = bookingRepository.findUpcomingReservedBookings(productId, LocalDate.now().minusDays(1));

        ProductDtos.AvailabilityOverviewDto dto = new ProductDtos.AvailabilityOverviewDto();
        dto.setProductId(productId);
        dto.setProductStatus(product.getStatus());
        dto.setOwnerWindows(windows.stream().map(w -> {
            ProductDtos.AvailabilityRangeDto r = new ProductDtos.AvailabilityRangeDto();
            r.setAvailabilityId(w.getAvailabilityId());
            r.setStartDate(w.getStartDate());
            r.setEndDate(w.getEndDate());
            r.setAvailable(w.isAvailable());
            return r;
        }).toList());
        dto.setBookedRanges(reserved.stream()
                .map(b -> new ProductDtos.BookedRangeDto(b.getStartDate(), b.getEndDate()))
                .toList());
        return dto;
    }

    @Transactional
    public ProductDtos.AvailabilityOverviewDto updateAvailability(
            Long productId,
            ProductDtos.AvailabilityUpdateRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!product.getOwner().getUserId().equals(currentUserId)) {
            throw new ForbiddenException("Only the owner can update product availability");
        }

        for (ProductDtos.AvailabilityRangeDto r : request.getRanges()) {
            if (r.getEndDate().isBefore(r.getStartDate())) {
                throw new BadRequestException("Availability end date cannot be before start date");
            }
        }

        availabilityRepository.deleteByProductProductId(productId);
        availabilityRepository.flush();

        for (ProductDtos.AvailabilityRangeDto r : request.getRanges()) {
            Availability av = new Availability();
            av.setProduct(product);
            av.setStartDate(r.getStartDate());
            av.setEndDate(r.getEndDate());
            av.setAvailable(r.isAvailable());
            availabilityRepository.save(av);
        }

        return getAvailabilityOverview(productId);
    }

    public ProductDtos.AvailabilityCheckResponse checkAvailability(Long productId, LocalDate startDate, LocalDate endDate) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return evaluateAvailability(product, startDate, endDate);
    }

    public ProductDtos.AvailabilityCheckResponse evaluateAvailability(Product product, LocalDate startDate, LocalDate endDate) {
        ProductDtos.AvailabilityCheckResponse response = new ProductDtos.AvailabilityCheckResponse();
        PricingPeriod period = product.getPricingPeriod() != null ? product.getPricingPeriod() : PricingPeriod.DAY;
        BigDecimal unitPrice = (period == PricingPeriod.WEEK && product.getWeeklyRent() != null)
                ? product.getWeeklyRent()
                : product.getDailyRent();
        BigDecimal deposit = product.getSecurityDeposit() != null ? product.getSecurityDeposit() : BigDecimal.ZERO;

        response.setPricingPeriod(period);
        response.setUnitPrice(unitPrice);
        response.setDailyRent(product.getDailyRent());
        response.setSecurityDeposit(deposit);

        if (startDate == null || endDate == null) {
            response.setAvailable(false);
            response.setReason("Please select both check-in and checkout dates");
            return response;
        }
        if (startDate.isBefore(LocalDate.now())) {
            response.setAvailable(false);
            response.setReason("Check-in date cannot be in the past");
            return response;
        }
        if (!endDate.isAfter(startDate)) {
            response.setAvailable(false);
            response.setReason("Checkout date must be at least 1 day after check-in date");
            return response;
        }

        int days = (int) ChronoUnit.DAYS.between(startDate, endDate);
        int billingUnits = (period == PricingPeriod.WEEK) ? Math.max(1, (int) Math.ceil(days / 7.0)) : days;
        BigDecimal rentalAmount = unitPrice.multiply(BigDecimal.valueOf(billingUnits)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal platformFee = rentalAmount.multiply(platformFeeRate).setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = rentalAmount.add(platformFee).add(deposit).setScale(2, RoundingMode.HALF_UP);

        response.setRentalDays(days);
        response.setBillingUnits(billingUnits);
        response.setRentalAmount(rentalAmount);
        response.setPlatformFee(platformFee);
        response.setTotalRent(rentalAmount);
        response.setTotalAmount(totalAmount);

        if (product.getStatus() != ProductStatus.ACTIVE || product.getApprovalStatus() != ApprovalStatus.APPROVED) {
            response.setAvailable(false);
            response.setReason("This listing is currently not active for booking");
            return response;
        }

        List<Availability> windows = availabilityRepository.findByProductProductIdOrderByStartDateAsc(product.getProductId());
        List<Availability> blockedWindows = windows.stream().filter(w -> !w.isAvailable()).toList();
        for (Availability blocked : blockedWindows) {
            boolean overlaps = blocked.getStartDate().equals(blocked.getEndDate())
                    ? (!blocked.getStartDate().isBefore(startDate) && blocked.getStartDate().isBefore(endDate))
                    : (blocked.getStartDate().isBefore(endDate) && blocked.getEndDate().isAfter(startDate));
            if (overlaps) {
                response.setAvailable(false);
                response.setReason("Selected dates overlap with owner-blocked dates");
                return response;
            }
        }

        List<Availability> openWindows = windows.stream().filter(Availability::isAvailable).toList();
        if (!openWindows.isEmpty()) {
            boolean fitsInOpenWindow = openWindows.stream()
                    .anyMatch(w -> !w.getStartDate().isAfter(startDate) && !w.getEndDate().isBefore(endDate));
            if (!fitsInOpenWindow) {
                response.setAvailable(false);
                response.setReason("Selected dates are outside the owner's available date window");
                return response;
            }
        }

        List<Booking> overlaps = bookingRepository.findOverlappingReservedBookings(
                product.getProductId(), startDate, endDate);
        if (!overlaps.isEmpty()) {
            response.setAvailable(false);
            response.setReason("Item is already booked for the selected dates");
            return response;
        }

        response.setAvailable(true);
        response.setReason("Available for booking");
        return response;
    }
}
