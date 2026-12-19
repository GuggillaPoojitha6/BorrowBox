package com.borrowbox.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.borrowbox.dto.BookingDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Availability;
import com.borrowbox.entity.Category;
import com.borrowbox.entity.Favourite;
import com.borrowbox.entity.Location;
import com.borrowbox.entity.Product;
import com.borrowbox.entity.ProductImage;
import com.borrowbox.entity.User;
import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.enums.ProductCondition;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.AvailabilityRepository;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.CategoryRepository;
import com.borrowbox.repository.DisputeRepository;
import com.borrowbox.repository.FavouriteRepository;
import com.borrowbox.repository.LocationRepository;
import com.borrowbox.repository.PaymentTransactionRepository;
import com.borrowbox.repository.ProductImageRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;

import jakarta.persistence.criteria.Predicate;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final ProductImageRepository productImageRepository;
    private final AvailabilityRepository availabilityRepository;
    private final FavouriteRepository favouriteRepository;
    private final BookingRepository bookingRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final DisputeRepository disputeRepository;
    private final AvailabilityService availabilityService;
    private final FileStorageService fileStorageService;
    private final DtoMapper dtoMapper;
    private final int maxProductImages;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            LocationRepository locationRepository,
            ProductImageRepository productImageRepository,
            AvailabilityRepository availabilityRepository,
            FavouriteRepository favouriteRepository,
            BookingRepository bookingRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            DisputeRepository disputeRepository,
            AvailabilityService availabilityService,
            FileStorageService fileStorageService,
            DtoMapper dtoMapper,
            @Value("${borrowbox.storage.max-product-images:6}") int maxProductImages) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.productImageRepository = productImageRepository;
        this.availabilityRepository = availabilityRepository;
        this.favouriteRepository = favouriteRepository;
        this.bookingRepository = bookingRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.disputeRepository = disputeRepository;
        this.availabilityService = availabilityService;
        this.fileStorageService = fileStorageService;
        this.dtoMapper = dtoMapper;
        this.maxProductImages = maxProductImages;
    }

    @Transactional
    public ProductDtos.ProductDto createProduct(ProductDtos.ProductRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        User owner = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (request.getAvailableFrom() != null && request.getAvailableUntil() != null
                && request.getAvailableUntil().isBefore(request.getAvailableFrom())) {
            throw new BadRequestException("Availability end date cannot be before start date");
        }

        ProductStatus targetStatus = request.getStatus() == ProductStatus.DRAFT
                ? ProductStatus.DRAFT
                : ProductStatus.ACTIVE;

        PricingPeriod period = request.getPricingPeriod() != null ? request.getPricingPeriod() : PricingPeriod.DAY;

        Product product = new Product();
        product.setOwner(owner);
        product.setCategory(category);
        product.setTitle(request.getTitle().trim());
        product.setDescription(request.getDescription().trim());
        product.setHighlights(trimOrNull(request.getHighlights()));
        product.setPricingPeriod(period);
        if (period == PricingPeriod.WEEK) {
            BigDecimal weekly = request.getWeeklyRent() != null ? request.getWeeklyRent() : request.getDailyRent();
            product.setWeeklyRent(weekly);
            product.setDailyRent(weekly.divide(BigDecimal.valueOf(7), 2, RoundingMode.HALF_UP));
        } else {
            product.setDailyRent(request.getDailyRent());
            product.setWeeklyRent(request.getWeeklyRent() != null
                    ? request.getWeeklyRent()
                    : request.getDailyRent().multiply(BigDecimal.valueOf(6)));
        }
        product.setSecurityDeposit(request.getSecurityDeposit() != null ? request.getSecurityDeposit() : BigDecimal.ZERO);
        product.setCondition(request.getCondition());
        product.setCity(request.getCity().trim());
        product.setArea(request.getArea().trim());
        product.setPickupAddress(trimOrNull(request.getPickupAddress()));
        product.setInstantBooking(request.isInstantBooking());
        product.setApprovalStatus(ApprovalStatus.APPROVED);
        product.setStatus(targetStatus);

        resolveCoordinates(product, request.getLatitude(), request.getLongitude());

        Product saved = productRepository.save(product);

        if (request.getAvailableFrom() != null || request.getAvailableUntil() != null) {
            LocalDate from = request.getAvailableFrom() != null ? request.getAvailableFrom() : LocalDate.now();
            LocalDate until = request.getAvailableUntil() != null ? request.getAvailableUntil() : from.plusMonths(6);
            if (until.isBefore(from)) {
                throw new BadRequestException("Availability end date cannot be before start date");
            }
            Availability av = new Availability();
            av.setProduct(saved);
            av.setStartDate(from);
            av.setEndDate(until);
            av.setAvailable(true);
            availabilityRepository.save(av);
            saved.getAvailabilities().add(av);
        }

        return dtoMapper.toProductDto(saved, false, true);
    }

    @Transactional
    public ProductDtos.ProductDto uploadImages(Long productId, List<MultipartFile> files) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = findOwnedProduct(productId, currentUserId);

        if (files == null || files.isEmpty()) {
            throw new BadRequestException("Please select at least one image to upload");
        }

        long existingCount = productImageRepository.countByProductProductId(productId);
        if (existingCount + files.size() > maxProductImages) {
            throw new BadRequestException("Maximum " + maxProductImages + " images are allowed per item");
        }

        boolean hasPrimary = product.getImages().stream().anyMatch(ProductImage::isPrimary);
        int nextOrder = product.getImages().size();
        for (int i = 0; i < files.size(); i++) {
            String url = fileStorageService.storeImage(files.get(i), "products");
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setImageUrl(url);
            img.setPrimary(!hasPrimary && i == 0);
            img.setSortOrder(nextOrder + i);
            if (img.isPrimary()) {
                hasPrimary = true;
            }
            productImageRepository.save(img);
            product.getImages().add(img);
        }

        return dtoMapper.toProductDto(product, isFavourited(currentUserId, productId), true);
    }

    @Transactional
    public ProductDtos.ProductDto deleteImage(Long productId, Long imageId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = findOwnedProduct(productId, currentUserId);

        ProductImage target = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        if (!target.getProduct().getProductId().equals(productId)) {
            throw new ForbiddenException("Image does not belong to this item");
        }

        boolean wasPrimary = target.isPrimary();
        String url = target.getImageUrl();
        product.getImages().remove(target);
        productImageRepository.delete(target);
        fileStorageService.deleteImageIfLocal(url);

        if (wasPrimary && !product.getImages().isEmpty()) {
            ProductImage nextPrimary = product.getImages().get(0);
            nextPrimary.setPrimary(true);
            productImageRepository.save(nextPrimary);
        }

        return dtoMapper.toProductDto(product, isFavourited(currentUserId, productId), true);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<ProductDtos.ProductDto> searchProducts(
            String q,
            String city,
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            ProductCondition condition,
            PricingPeriod pricingPeriod,
            Double minRating,
            LocalDate startDate,
            LocalDate endDate,
            String sort,
            int page,
            int size) {

        Long currentUserId = SecurityUtils.getCurrentUserIdOrNull();

        Sort sortOrder = switch (sort != null ? sort.toLowerCase() : "newest") {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "dailyRent");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "dailyRent");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 40), sortOrder);

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ProductStatus.ACTIVE));
            predicates.add(cb.equal(root.get("approvalStatus"), ApprovalStatus.APPROVED));

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("area")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(root.get("category").get("categoryName")), pattern)
                ));
            }
            if (city != null && !city.isBlank()) {
                String cityPat = "%" + city.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("city")), cityPat),
                        cb.like(cb.lower(root.get("area")), cityPat)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("categoryId"), categoryId));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dailyRent"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dailyRent"), maxPrice));
            }
            if (condition != null) {
                predicates.add(cb.equal(root.get("condition"), condition));
            }
            if (pricingPeriod != null) {
                predicates.add(cb.equal(root.get("pricingPeriod"), pricingPeriod));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Product> results = productRepository.findAll(spec, pageable);
        Set<Long> favProductIds = loadFavouriteProductIds(currentUserId);

        List<Product> filtered = results.getContent();
        if (startDate != null && endDate != null) {
            filtered = filtered.stream()
                    .filter(p -> availabilityService.evaluateAvailability(p, startDate, endDate).isAvailable())
                    .toList();
        }

        List<ProductDtos.ProductDto> dtos = filtered.stream()
                .map(p -> dtoMapper.toProductDto(p, favProductIds.contains(p.getProductId()), false))
                .filter(dto -> minRating == null || (dto.getAverageRating() != null && dto.getAverageRating() >= minRating))
                .toList();

        boolean postFiltered = (startDate != null && endDate != null) || minRating != null;
        return new ProductDtos.PagedResponse<>(
                dtos,
                results.getNumber(),
                results.getSize(),
                postFiltered ? dtos.size() : results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public ProductDtos.ProductDto getProductById(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        if (product.getStatus() == ProductStatus.REMOVED) {
            throw new ResourceNotFoundException("Item not found");
        }

        Long currentUserId = SecurityUtils.getCurrentUserIdOrNull();
        boolean isOwner = currentUserId != null && product.getOwner().getUserId().equals(currentUserId);
        boolean isAdmin = SecurityUtils.isAdmin();
        if (product.getStatus() == ProductStatus.DRAFT && !isOwner && !isAdmin) {
            throw new ResourceNotFoundException("Item not found");
        }

        boolean hasApprovedBooking = currentUserId != null
                && bookingRepository.hasQualifyingBookingForItem(productId, currentUserId);
        boolean revealExactLocation = isOwner || isAdmin || hasApprovedBooking;

        return dtoMapper.toProductDto(product, isFavourited(currentUserId, productId), revealExactLocation);
    }

    @Transactional
    public ProductDtos.ProductDto updateProduct(Long productId, ProductDtos.ProductRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = findOwnedProduct(productId, currentUserId);
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        PricingPeriod period = request.getPricingPeriod() != null ? request.getPricingPeriod() : PricingPeriod.DAY;

        product.setCategory(category);
        product.setTitle(request.getTitle().trim());
        product.setDescription(request.getDescription().trim());
        product.setHighlights(trimOrNull(request.getHighlights()));
        product.setPricingPeriod(period);
        if (period == PricingPeriod.WEEK) {
            BigDecimal weekly = request.getWeeklyRent() != null ? request.getWeeklyRent() : request.getDailyRent();
            product.setWeeklyRent(weekly);
            product.setDailyRent(weekly.divide(BigDecimal.valueOf(7), 2, RoundingMode.HALF_UP));
        } else {
            product.setDailyRent(request.getDailyRent());
            product.setWeeklyRent(request.getWeeklyRent() != null
                    ? request.getWeeklyRent()
                    : request.getDailyRent().multiply(BigDecimal.valueOf(6)));
        }
        product.setSecurityDeposit(request.getSecurityDeposit() != null ? request.getSecurityDeposit() : BigDecimal.ZERO);
        product.setCondition(request.getCondition());
        product.setCity(request.getCity().trim());
        product.setArea(request.getArea().trim());
        product.setPickupAddress(trimOrNull(request.getPickupAddress()));
        product.setInstantBooking(request.isInstantBooking());
        resolveCoordinates(product, request.getLatitude(), request.getLongitude());

        if (request.getStatus() != null && request.getStatus() != ProductStatus.REMOVED) {
            product.setStatus(request.getStatus());
        }

        if (request.getAvailableFrom() != null && request.getAvailableUntil() != null) {
            if (request.getAvailableUntil().isBefore(request.getAvailableFrom())) {
                throw new BadRequestException("Availability end date cannot be before start date");
            }
            availabilityRepository.deleteByProductProductId(productId);
            availabilityRepository.flush();
            Availability av = new Availability();
            av.setProduct(product);
            av.setStartDate(request.getAvailableFrom());
            av.setEndDate(request.getAvailableUntil());
            av.setAvailable(true);
            availabilityRepository.save(av);
            product.getAvailabilities().clear();
            product.getAvailabilities().add(av);
        }

        Product saved = productRepository.save(product);
        return dtoMapper.toProductDto(saved, isFavourited(currentUserId, productId), true);
    }

    @Transactional
    public ProductDtos.ProductDto updateProductStatus(Long productId, ProductStatus newStatus) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = findOwnedProduct(productId, currentUserId);
        if (newStatus == ProductStatus.REMOVED) {
            throw new BadRequestException("Use DELETE endpoint to remove a listing");
        }
        product.setStatus(newStatus);
        Product saved = productRepository.save(product);
        return dtoMapper.toProductDto(saved, isFavourited(currentUserId, productId), true);
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Product product = findOwnedProduct(productId, currentUserId);

        boolean hasActiveBookings = !bookingRepository.findUpcomingReservedBookings(productId, LocalDate.now()).isEmpty();
        if (hasActiveBookings) {
            throw new BadRequestException("Cannot delete an item with active or upcoming approved bookings");
        }

        product.setStatus(ProductStatus.REMOVED);
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<ProductDtos.ProductDto> getOwnerListings(ProductStatus status, int page, int size) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "updatedAt"));

        Page<Product> results = (status != null)
                ? productRepository.findByOwnerUserIdAndStatus(currentUserId, status, pageable)
                : productRepository.findByOwnerUserIdAndStatusNot(currentUserId, ProductStatus.REMOVED, pageable);

        Set<Long> favIds = loadFavouriteProductIds(currentUserId);
        List<ProductDtos.ProductDto> dtos = results.getContent().stream()
                .map(p -> dtoMapper.toProductDto(p, favIds.contains(p.getProductId()), true))
                .toList();

        return new ProductDtos.PagedResponse<>(
                dtos, results.getNumber(), results.getSize(),
                results.getTotalElements(), results.getTotalPages(), results.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public ProductDtos.OwnerDashboardDto getOwnerDashboard() {
        Long ownerId = SecurityUtils.getCurrentUserId();
        ProductDtos.OwnerDashboardDto dto = new ProductDtos.OwnerDashboardDto();
        dto.setTotalListings(productRepository.countByOwnerUserIdAndStatusNot(ownerId, ProductStatus.REMOVED));
        dto.setActiveListings(productRepository.countByOwnerUserIdAndStatus(ownerId, ProductStatus.ACTIVE));
        dto.setPausedListings(productRepository.countByOwnerUserIdAndStatus(ownerId, ProductStatus.PAUSED));
        dto.setDraftListings(productRepository.countByOwnerUserIdAndStatus(ownerId, ProductStatus.DRAFT));
        dto.setPendingBookingRequests(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.PENDING));
        dto.setApprovedBookings(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.APPROVED));
        dto.setExchangeReportsAwaitingAck(paymentTransactionRepository.countByPayeeUserIdAndPaymentStatus(ownerId, PaymentStatus.BORROWER_REPORTED));
        dto.setConfirmedBookings(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.CONFIRMED));
        dto.setActiveRentals(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.ACTIVE));
        dto.setPendingReturns(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.RETURN_REQUESTED));
        dto.setCompletedRentals(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.COMPLETED));
        dto.setOpenDisputes(bookingRepository.countByOwnerUserIdAndBookingStatus(ownerId, BookingStatus.DISPUTED));
        BigDecimal earnings = bookingRepository.sumOwnerEarnings(ownerId);
        dto.setTotalEarnings(earnings != null ? earnings : BigDecimal.ZERO);

        List<BookingDtos.BookingDto> recent = bookingRepository
                .findByOwner(ownerId, null, PageRequest.of(0, 6))
                .getContent()
                .stream()
                .map(b -> dtoMapper.toBookingDto(b, ownerId))
                .toList();
        dto.setRecentActivity(recent);
        return dto;
    }

    private void resolveCoordinates(Product product, BigDecimal lat, BigDecimal lng) {
        if (lat != null && lng != null) {
            product.setLatitude(lat);
            product.setLongitude(lng);
            return;
        }
        Optional<Location> matched = locationRepository.findFirstByCityIgnoreCaseAndAreaIgnoreCaseAndActiveTrue(
        product.getCity(), product.getArea());
        if (matched.isPresent()) {
            Location loc = matched.get();
            product.setLocation(loc);
            product.setLatitude(loc.getLatitude());
            product.setLongitude(loc.getLongitude());
        } else if (product.getCity().equalsIgnoreCase("Hyderabad")) {
            product.setLatitude(new BigDecimal("17.4126000"));
            product.setLongitude(new BigDecimal("78.4400000"));
        } else {
            product.setLatitude(new BigDecimal("17.3850000"));
            product.setLongitude(new BigDecimal("78.4867000"));
        }
    }

    private Product findOwnedProduct(Long productId, Long currentUserId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        if (product.getStatus() == ProductStatus.REMOVED) {
            throw new ResourceNotFoundException("Item not found");
        }
        if (!product.getOwner().getUserId().equals(currentUserId)) {
            throw new ForbiddenException("Only the owner who created this listing can modify it");
        }
        return product;
    }

    private boolean isFavourited(Long userId, Long productId) {
        return userId != null && favouriteRepository.existsByUserUserIdAndProductProductId(userId, productId);
    }

    private Set<Long> loadFavouriteProductIds(Long userId) {
        if (userId == null) return Collections.emptySet();
        Set<Long> ids = new HashSet<>();
        for (Favourite fav : favouriteRepository.findByUserUserIdOrderByCreatedAtDesc(userId)) {
            ids.add(fav.getProduct().getProductId());
        }
        return ids;
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
