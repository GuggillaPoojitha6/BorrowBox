package com.borrowbox.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.borrowbox.dto.AuthDtos;
import com.borrowbox.dto.BookingDtos;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Booking;
import com.borrowbox.entity.Product;
import com.borrowbox.entity.User;
import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.DisputeStatus;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.ConversationRepository;
import com.borrowbox.repository.DepositTransactionRepository;
import com.borrowbox.repository.DisputeRepository;
import com.borrowbox.repository.NotificationRepository;
import com.borrowbox.repository.PaymentTransactionRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.repository.ReviewRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;

import jakarta.persistence.criteria.Predicate;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final BookingRepository bookingRepository;
    private final DisputeRepository disputeRepository;
    private final PaymentTransactionRepository paymentRepository;
    private final DepositTransactionRepository depositRepository;
    private final ConversationRepository conversationRepository;
    private final NotificationRepository notificationRepository;
    private final ReviewRepository reviewRepository;
    private final AuditLogService auditLogService;
    private final ConversationService conversationService;
    private final DtoMapper dtoMapper;

    public AdminService(
            UserRepository userRepository,
            ProductRepository productRepository,
            BookingRepository bookingRepository,
            DisputeRepository disputeRepository,
            PaymentTransactionRepository paymentRepository,
            DepositTransactionRepository depositRepository,
            ConversationRepository conversationRepository,
            NotificationRepository notificationRepository,
            ReviewRepository reviewRepository,
            AuditLogService auditLogService,
            ConversationService conversationService,
            DtoMapper dtoMapper) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.bookingRepository = bookingRepository;
        this.disputeRepository = disputeRepository;
        this.paymentRepository = paymentRepository;
        this.depositRepository = depositRepository;
        this.conversationRepository = conversationRepository;
        this.notificationRepository = notificationRepository;
        this.reviewRepository = reviewRepository;
        this.auditLogService = auditLogService;
        this.conversationService = conversationService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public CommonDtos.AdminDashboardDto getDashboardStats() {
        CommonDtos.AdminDashboardDto dto = new CommonDtos.AdminDashboardDto();
        dto.setTotalUsers(userRepository.count());
        dto.setTotalProducts(productRepository.countByStatusNot(ProductStatus.REMOVED));
        dto.setActiveProducts(productRepository.countByStatus(ProductStatus.ACTIVE));
        dto.setPendingApprovals(productRepository.countByApprovalStatusAndStatusNot(ApprovalStatus.PENDING, ProductStatus.REMOVED));
        dto.setTotalBookings(bookingRepository.count());
        dto.setPendingRequests(bookingRepository.countByBookingStatus(BookingStatus.PENDING));
        dto.setActiveRentals(bookingRepository.countByBookingStatus(BookingStatus.ACTIVE));
        dto.setCompletedBookings(bookingRepository.countByBookingStatus(BookingStatus.COMPLETED));
        dto.setOpenDisputes(disputeRepository.countByDisputeStatusIn(
                List.of(DisputeStatus.OPEN, DisputeStatus.UNDER_REVIEW)));

        BigDecimal volume = paymentRepository.sumRentalAmountByStatus(PaymentStatus.CONFIRMED);
        BigDecimal fees = paymentRepository.sumPlatformFeeByStatus(PaymentStatus.CONFIRMED);
        BigDecimal held = depositRepository.sumDepositByStatus(DepositRefundStatus.HELD);
        dto.setTotalRentalVolume(volume != null ? volume : BigDecimal.ZERO);
        dto.setTotalPlatformFees(fees != null ? fees : BigDecimal.ZERO);
        dto.setTotalDepositsHeld(held != null ? held : BigDecimal.ZERO);
        return dto;
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<AuthDtos.UserSummaryDto> getUsers(String q, AccountStatus status, int page, int size) {
        Page<User> results = userRepository.searchUsers(q, status, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(dtoMapper::toUserSummary).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional
    public AuthDtos.UserSummaryDto updateUserStatus(Long targetUserId, AccountStatus status) {
        Long adminId = SecurityUtils.getCurrentUserId();
        if (targetUserId.equals(adminId) && status == AccountStatus.SUSPENDED) {
            throw new BadRequestException("Admin cannot suspend their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setAccountStatus(status);
        User saved = userRepository.save(user);
        auditLogService.record("USER_STATUS_UPDATED", "USER", targetUserId,
                "Updated status of " + user.getEmail() + " to " + status);
        return dtoMapper.toUserSummary(saved);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<ProductDtos.ProductDto> getProducts(
            String q, ProductStatus status, Long categoryId, int page, int size) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else {
                predicates.add(cb.notEqual(root.get("status"), ProductStatus.REMOVED));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("categoryId"), categoryId));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(root.get("owner").get("fullName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Product> results = productRepository.findAll(spec,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "createdAt")));
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(p -> dtoMapper.toProductDto(p, false, true)).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional
    public ProductDtos.ProductDto updateItemApproval(Long itemId, ApprovalStatus approvalStatus) {
        Product product = productRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        product.setApprovalStatus(approvalStatus);
        if (approvalStatus == ApprovalStatus.REJECTED) {
            product.setStatus(ProductStatus.PAUSED);
        }
        Product saved = productRepository.save(product);
        auditLogService.record("ITEM_MODERATION_UPDATED", "ITEM", itemId,
                "Updated moderation status for \"" + product.getTitle() + "\" to " + approvalStatus);
        return dtoMapper.toProductDto(saved, false, true);
    }

    @Transactional
    public void removeProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        product.setStatus(ProductStatus.REMOVED);
        productRepository.save(product);
        auditLogService.record("ITEM_REMOVED", "ITEM", productId,
                "Admin deactivated listing \"" + product.getTitle() + "\"");
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getBookings(BookingStatus status, String q, int page, int size) {
        Page<Booking> results = bookingRepository.findAllForAdmin(
                status, q, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(b -> dtoMapper.toBookingDto(b, null)).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingDto getBookingDetails(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return dtoMapper.toBookingDto(booking, null);
    }

    @Transactional
    public CommonDtos.AdminFinanceOverviewDto getFinanceOverview() {
        CommonDtos.AdminFinanceOverviewDto dto = new CommonDtos.AdminFinanceOverviewDto();
        BigDecimal volume = paymentRepository.sumRentalAmountByStatus(PaymentStatus.CONFIRMED);
        BigDecimal fees = paymentRepository.sumPlatformFeeByStatus(PaymentStatus.CONFIRMED);
        BigDecimal held = depositRepository.sumDepositByStatus(DepositRefundStatus.HELD);
        BigDecimal refunded = depositRepository.sumTotalRefunded();

        dto.setTotalRentalVolume(volume != null ? volume : BigDecimal.ZERO);
        dto.setTotalPlatformFees(fees != null ? fees : BigDecimal.ZERO);
        dto.setDepositsHeld(held != null ? held : BigDecimal.ZERO);
        dto.setDepositsRefunded(refunded != null ? refunded : BigDecimal.ZERO);
        dto.setRecentPayments(paymentRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 25))
                .getContent().stream().map(dtoMapper::toPaymentDto).toList());
        dto.setRecentDeposits(depositRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 25))
                .getContent().stream().map(dtoMapper::toDepositDto).toList());

        auditLogService.record("FINANCE_LEDGER_VIEWED", "FINANCE", null, "Viewed simulated payment & deposit ledger");
        return dto;
    }

    @Transactional
    public List<CommonDtos.ConversationDto> getCommunicationOverview() {
        auditLogService.record("COMMUNICATIONS_OVERVIEW_VIEWED", "CONVERSATION", null,
                "Viewed conversation metadata overview (private message bodies restricted)");
        return conversationRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(c -> {
                    CommonDtos.ConversationDto dto = conversationService.toConversationDto(c, null);
                    // Restrict sensitive message body text in admin overview unless disputed
                    dto.setLastMessage("[Restricted — metadata only]");
                    return dto;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.NotificationDto> getNotificationsOverview() {
        return notificationRepository.findAll(PageRequest.of(0, 30, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream().map(dtoMapper::toNotificationDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ProductDto> getMapItemsOverview() {
        return productRepository.findByStatusNotAndLatitudeIsNotNullAndLongitudeIsNotNull(ProductStatus.REMOVED)
                .stream()
                .map(p -> dtoMapper.toProductDto(p, false, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<CommonDtos.AuditLogDto> getAuditLogs(int page, int size) {
        return auditLogService.getAuditLogs(page, size);
    }

    @Transactional(readOnly = true)
    public CommonDtos.AdminReportsDto getReports() {
        CommonDtos.AdminReportsDto reports = new CommonDtos.AdminReportsDto();

        Map<String, Long> userStats = new LinkedHashMap<>();
        userStats.put("TOTAL", userRepository.count());
        userStats.put("ACTIVE", userRepository.countByAccountStatus(AccountStatus.ACTIVE));
        userStats.put("SUSPENDED", userRepository.countByAccountStatus(AccountStatus.SUSPENDED));
        reports.setUserStats(userStats);

        Map<String, Long> productStats = new LinkedHashMap<>();
        productStats.put("TOTAL", productRepository.countByStatusNot(ProductStatus.REMOVED));
        productStats.put("ACTIVE", productRepository.countByStatus(ProductStatus.ACTIVE));
        productStats.put("PAUSED", productRepository.countByStatus(ProductStatus.PAUSED));
        productStats.put("DRAFT", productRepository.countByStatus(ProductStatus.DRAFT));
        reports.setProductStats(productStats);

        Map<String, Long> bookingStats = new LinkedHashMap<>();
        bookingStats.put("TOTAL", bookingRepository.count());
        for (BookingStatus bs : BookingStatus.values()) {
            bookingStats.put(bs.name(), bookingRepository.countByBookingStatus(bs));
        }
        reports.setBookingStats(bookingStats);

        Map<String, Long> categoryStats = new LinkedHashMap<>();
        for (Object[] row : productRepository.countProductsByCategory()) {
            categoryStats.put((String) row[0], (Long) row[1]);
        }
        reports.setCategoryStats(categoryStats);

        return reports;
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<CommonDtos.ReviewDto> getReviews(int page, int size) {
        Page<com.borrowbox.entity.Review> results = reviewRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(dtoMapper::toReviewDto).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        com.borrowbox.entity.Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        reviewRepository.delete(review);
        auditLogService.record("REVIEW_MODERATED", "REVIEW", reviewId,
                "Admin removed review #" + reviewId + " on booking #" + review.getBooking().getBookingId());
    }
}
