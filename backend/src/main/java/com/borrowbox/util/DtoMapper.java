package com.borrowbox.util;

import com.borrowbox.dto.*;
import com.borrowbox.entity.*;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.repository.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
public class DtoMapper {

    private final ReviewRepository reviewRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final DepositTransactionRepository depositTransactionRepository;
    private final PickupConditionReportRepository pickupConditionReportRepository;
    private final ReturnConditionReportRepository returnConditionReportRepository;
    private final BookingStatusHistoryRepository bookingStatusHistoryRepository;

    public DtoMapper(
            ReviewRepository reviewRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            DepositTransactionRepository depositTransactionRepository,
            PickupConditionReportRepository pickupConditionReportRepository,
            ReturnConditionReportRepository returnConditionReportRepository,
            BookingStatusHistoryRepository bookingStatusHistoryRepository) {
        this.reviewRepository = reviewRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.depositTransactionRepository = depositTransactionRepository;
        this.pickupConditionReportRepository = pickupConditionReportRepository;
        this.returnConditionReportRepository = returnConditionReportRepository;
        this.bookingStatusHistoryRepository = bookingStatusHistoryRepository;
    }

    public AuthDtos.UserSummaryDto toUserSummary(User user) {
        AuthDtos.UserSummaryDto dto = new AuthDtos.UserSummaryDto();
        dto.setUserId(user.getUserId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setMobileNumber(user.getMobileNumber());
        dto.setProfileImage(user.getProfileImage());
        dto.setCity(user.getCity());
        dto.setArea(user.getArea());
        dto.setLatitude(user.getLatitude());
        dto.setLongitude(user.getLongitude());
        dto.setPreferredRole(user.getPreferredRole());
        dto.setVerified(user.isVerified());
        dto.setAccountStatus(user.getAccountStatus());
        dto.setRoles(user.getRoles().stream().map(r -> r.getRoleName().name()).sorted().toList());
        dto.setCreatedAt(user.getCreatedAt());
        Double avg = reviewRepository.findAverageRatingForUser(user.getUserId());
        dto.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
        dto.setReviewCount(reviewRepository.countByReviewedUserUserId(user.getUserId()));
        return dto;
    }

    public UserDtos.PublicUserDto toPublicUser(User user) {
        return toPublicUser(user, false);
    }

    public UserDtos.PublicUserDto toPublicUser(User user, boolean revealContact) {
        UserDtos.PublicUserDto dto = new UserDtos.PublicUserDto();
        dto.setUserId(user.getUserId());
        dto.setFullName(user.getFullName());
        dto.setProfileImage(user.getProfileImage());
        dto.setCity(user.getCity());
        dto.setArea(user.getArea());
        dto.setVerified(user.isVerified());
        dto.setContactVisible(revealContact);
        dto.setMobileNumber(revealContact ? user.getMobileNumber() : null);
        dto.setCreatedAt(user.getCreatedAt());
        Double avg = reviewRepository.findAverageRatingForUser(user.getUserId());
        dto.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
        dto.setReviewCount(reviewRepository.countByReviewedUserUserId(user.getUserId()));
        return dto;
    }

    public CategoryDtos.CategoryDto toCategoryDto(Category cat) {
        CategoryDtos.CategoryDto dto = new CategoryDtos.CategoryDto();
        dto.setCategoryId(cat.getCategoryId());
        dto.setCategoryName(cat.getCategoryName());
        dto.setSlug(cat.getSlug());
        dto.setDescription(cat.getDescription());
        dto.setIcon(cat.getIcon());
        dto.setActive(cat.isActive());
        return dto;
    }

    public ProductDtos.ProductDto toProductDto(Product product, boolean isFavourite) {
        return toProductDto(product, isFavourite, false);
    }

    public ProductDtos.ProductDto toProductDto(Product product, boolean isFavourite, boolean revealExactLocation) {
        ProductDtos.ProductDto dto = new ProductDtos.ProductDto();
        dto.setProductId(product.getProductId());
        dto.setTitle(product.getTitle());
        dto.setDescription(product.getDescription());
        dto.setHighlightsList(parseHighlights(product.getHighlights()));
        dto.setDailyRent(product.getDailyRent());
        dto.setWeeklyRent(product.getWeeklyRent());
        PricingPeriod period = product.getPricingPeriod() != null ? product.getPricingPeriod() : PricingPeriod.DAY;
        dto.setPricingPeriod(period);
        BigDecimal displayPrice = (period == PricingPeriod.WEEK && product.getWeeklyRent() != null)
                ? product.getWeeklyRent()
                : product.getDailyRent();
        dto.setDisplayPrice(displayPrice);
        dto.setSecurityDeposit(product.getSecurityDeposit());
        dto.setCondition(product.getCondition());
        dto.setCity(product.getCity());
        dto.setArea(product.getArea());
        dto.setExactLocationVisible(revealExactLocation);

        if (revealExactLocation) {
            dto.setPickupAddress(product.getPickupAddress() != null && !product.getPickupAddress().isBlank()
                    ? product.getPickupAddress()
                    : product.getArea() + ", " + product.getCity());
            dto.setLatitude(product.getLatitude());
            dto.setLongitude(product.getLongitude());
        } else {
            dto.setPickupAddress(product.getArea() + ", " + product.getCity() + " (Exact address revealed after booking approval)");
            dto.setLatitude(product.getLatitude() != null ? product.getLatitude().setScale(2, RoundingMode.HALF_UP) : null);
            dto.setLongitude(product.getLongitude() != null ? product.getLongitude().setScale(2, RoundingMode.HALF_UP) : null);
        }

        dto.setInstantBooking(product.isInstantBooking());
        dto.setApprovalStatus(product.getApprovalStatus());
        dto.setStatus(product.getStatus());
        dto.setCategory(toCategoryDto(product.getCategory()));
        dto.setOwner(toPublicUser(product.getOwner(), revealExactLocation));
        dto.setFavourite(isFavourite);
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());

        Double itemAvg = reviewRepository.findAverageRatingForItem(product.getProductId());
        long itemCount = reviewRepository.countByItemProductId(product.getProductId());
        if (itemCount > 0 && itemAvg != null) {
            dto.setAverageRating(Math.round(itemAvg * 10.0) / 10.0);
            dto.setReviewCount(itemCount);
        } else {
            dto.setAverageRating(dto.getOwner().getAverageRating());
            dto.setReviewCount(dto.getOwner().getReviewCount());
        }

        List<ProductDtos.ProductImageDto> imgs = product.getImages().stream().map(img -> {
            ProductDtos.ProductImageDto idto = new ProductDtos.ProductImageDto();
            idto.setImageId(img.getImageId());
            idto.setImageUrl(img.getImageUrl());
            idto.setPrimary(img.isPrimary());
            return idto;
        }).toList();
        dto.setImages(imgs);

        List<ProductDtos.AvailabilityRangeDto> avails = product.getAvailabilities().stream().map(av -> {
            ProductDtos.AvailabilityRangeDto adto = new ProductDtos.AvailabilityRangeDto();
            adto.setAvailabilityId(av.getAvailabilityId());
            adto.setStartDate(av.getStartDate());
            adto.setEndDate(av.getEndDate());
            adto.setAvailable(av.isAvailable());
            return adto;
        }).toList();
        dto.setAvailabilities(avails);
        return dto;
    }

    public BookingDtos.BookingDto toBookingDto(Booking booking, Long currentUserId) {
        BookingDtos.BookingDto dto = new BookingDtos.BookingDto();
        dto.setBookingId(booking.getBookingId());
        Product p = booking.getProduct();
        dto.setProductId(p.getProductId());
        dto.setProductTitle(p.getTitle());
        dto.setProductCity(p.getCity());
        dto.setProductArea(p.getArea());
        dto.setProductImageUrl(p.getImages().stream()
                .filter(ProductImage::isPrimary)
                .findFirst()
                .or(() -> p.getImages().stream().findFirst())
                .map(ProductImage::getImageUrl)
                .orElse(null));

        boolean revealPickup = switch (booking.getBookingStatus()) {
            case APPROVED, CONFIRMED, ACTIVE, RETURN_REQUESTED, RETURNED, COMPLETED, DISPUTED -> true;
            default -> false;
        };
        dto.setPickupDetailsVisible(revealPickup);
        if (revealPickup) {
            dto.setPickupAddress(p.getPickupAddress() != null && !p.getPickupAddress().isBlank()
                    ? p.getPickupAddress()
                    : p.getArea() + ", " + p.getCity());
            dto.setLatitude(p.getLatitude());
            dto.setLongitude(p.getLongitude());
            dto.setPickupCode(booking.getPickupCode());
        } else {
            dto.setPickupAddress(p.getArea() + ", " + p.getCity() + " (Shared after approval)");
            dto.setLatitude(p.getLatitude() != null ? p.getLatitude().setScale(2, RoundingMode.HALF_UP) : null);
            dto.setLongitude(p.getLongitude() != null ? p.getLongitude().setScale(2, RoundingMode.HALF_UP) : null);
        }

        dto.setOwner(toPublicUser(booking.getOwner(), revealPickup));
        dto.setBorrower(toPublicUser(booking.getBorrower(), revealPickup));
        dto.setStartDate(booking.getStartDate());
        dto.setEndDate(booking.getEndDate());
        dto.setRentalDays(booking.getRentalDays());
        dto.setPricingPeriod(booking.getPricingPeriod());
        dto.setUnitPrice(booking.getUnitPrice());
        dto.setDailyRent(booking.getDailyRent());
        dto.setRentalAmount(booking.getRentalAmount());
        dto.setPlatformFee(booking.getPlatformFee());
        dto.setSecurityDeposit(booking.getSecurityDeposit());
        dto.setTotalRent(booking.getTotalRent());
        dto.setTotalAmount(booking.getTotalAmount());
        dto.setBorrowerMessage(booking.getBorrowerMessage());
        dto.setBookingStatus(booking.getBookingStatus());
        dto.setProposedReturnDate(booking.getProposedReturnDate());
        dto.setProposedReturnTime(booking.getProposedReturnTime());
        dto.setProposedReturnLocation(booking.getProposedReturnLocation());
        dto.setReturnRequestedAt(booking.getReturnRequestedAt());
        dto.setRequestedAt(booking.getRequestedAt());
        dto.setUpdatedAt(booking.getUpdatedAt());

        paymentTransactionRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(booking.getBookingId())
                .ifPresent(pt -> dto.setPayment(toPaymentDto(pt)));
        depositTransactionRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(booking.getBookingId())
                .ifPresent(dt -> dto.setDeposit(toDepositDto(dt)));
        pickupConditionReportRepository.findByBookingBookingId(booking.getBookingId())
                .ifPresent(pr -> {
                    BookingDtos.ConditionReportDto cr = new BookingDtos.ConditionReportDto();
                    cr.setReportId(pr.getReportId());
                    cr.setRecordedByName(pr.getRecordedBy().getFullName());
                    cr.setConditionNotes(pr.getConditionNotes());
                    cr.setEventDate(pr.getPickupDate());
                    cr.setEventTime(pr.getPickupTime());
                    cr.setEventLocation(pr.getMeetingLocation());
                    cr.setOwnerConfirmed(pr.isOwnerConfirmed());
                    cr.setOwnerConfirmedAt(pr.getOwnerConfirmedAt());
                    cr.setBorrowerConfirmed(pr.isBorrowerConfirmed());
                    cr.setBorrowerConfirmedAt(pr.getBorrowerConfirmedAt());
                    cr.setPhotoUrls(pr.getPhotoUrls());
                    cr.setDamageFound(false);
                    cr.setDeductionAmount(BigDecimal.ZERO);
                    cr.setTimestamp(pr.getRecordedAt());
                    dto.setPickupReport(cr);
                });
        returnConditionReportRepository.findByBookingBookingId(booking.getBookingId())
                .ifPresent(rr -> {
                    BookingDtos.ConditionReportDto cr = new BookingDtos.ConditionReportDto();
                    cr.setReportId(rr.getReportId());
                    cr.setRecordedByName(rr.getVerifiedBy().getFullName());
                    cr.setConditionNotes(rr.getConditionNotes());
                    cr.setItemCondition(rr.getItemCondition());
                    cr.setEventDate(rr.getReturnDate());
                    cr.setEventTime(rr.getReturnTime());
                    cr.setEventLocation(rr.getReturnLocation());
                    cr.setOwnerConfirmed(rr.isOwnerConfirmed());
                    cr.setOwnerConfirmedAt(rr.getOwnerConfirmedAt());
                    cr.setBorrowerConfirmed(rr.isBorrowerConfirmed());
                    cr.setBorrowerConfirmedAt(rr.getBorrowerConfirmedAt());
                    cr.setDamageFound(rr.isDamageFound());
                    cr.setDeductionAmount(rr.getDeductionAmount());
                    cr.setPhotoUrls(rr.getPhotoUrls());
                    cr.setTimestamp(rr.getVerifiedAt());
                    dto.setReturnReport(cr);
                });

        List<BookingDtos.StatusHistoryDto> history = bookingStatusHistoryRepository
                .findByBookingBookingIdOrderByChangedAtAsc(booking.getBookingId())
                .stream()
                .map(h -> {
                    BookingDtos.StatusHistoryDto hd = new BookingDtos.StatusHistoryDto();
                    hd.setFromStatus(h.getFromStatus() != null ? h.getFromStatus().name() : null);
                    hd.setToStatus(h.getToStatus().name());
                    hd.setChangedByName(h.getChangedBy() != null ? h.getChangedBy().getFullName() : "System");
                    hd.setNotes(h.getNotes());
                    hd.setChangedAt(h.getChangedAt());
                    return hd;
                }).toList();
        dto.setStatusHistory(history);

        if (currentUserId != null) {
            dto.setReviewedByCurrentUser(reviewRepository.existsByBookingBookingIdAndReviewerUserId(booking.getBookingId(), currentUserId));
        }
        return dto;
    }

    public BookingDtos.PaymentTransactionDto toPaymentDto(PaymentTransaction pt) {
        BookingDtos.PaymentTransactionDto dto = new BookingDtos.PaymentTransactionDto();
        dto.setTransactionId(pt.getTransactionId());
        dto.setBookingId(pt.getBooking().getBookingId());
        dto.setItemTitle(pt.getBooking().getProduct().getTitle());
        dto.setPayerName(pt.getPayer().getFullName());
        dto.setPayeeName(pt.getPayee().getFullName());
        dto.setRentalAmount(pt.getRentalAmount());
        dto.setPlatformFee(pt.getPlatformFee());
        dto.setSecurityDeposit(pt.getSecurityDeposit());
        dto.setTotalAmount(pt.getTotalAmount());
        dto.setPaymentMethod(pt.getPaymentMethod());
        dto.setPaymentStatus(pt.getPaymentStatus());
        dto.setTransactionReference(pt.getTransactionReference());
        dto.setSimulated(pt.isSimulated());
        dto.setNotes(pt.getNotes());
        dto.setAmountReported(pt.getAmountReported());
        dto.setExchangeDate(pt.getExchangeDate());
        dto.setExchangeTime(pt.getExchangeTime());
        dto.setExchangeLocation(pt.getExchangeLocation());
        dto.setExchangeType(pt.getExchangeType());
        dto.setReportedByName(pt.getReportedBy() != null ? pt.getReportedBy().getFullName() : null);
        dto.setReportedAt(pt.getReportedAt());
        dto.setConfirmedAmount(pt.getConfirmedAmount());
        dto.setOwnerAcknowledgementNotes(pt.getOwnerAcknowledgementNotes());
        dto.setAcknowledgedByName(pt.getAcknowledgedBy() != null ? pt.getAcknowledgedBy().getFullName() : null);
        dto.setAcknowledgedAt(pt.getAcknowledgedAt());
        dto.setTransactionDate(pt.getTransactionDate());
        return dto;
    }

    public BookingDtos.DepositTransactionDto toDepositDto(DepositTransaction dt) {
        BookingDtos.DepositTransactionDto dto = new BookingDtos.DepositTransactionDto();
        dto.setDepositId(dt.getDepositId());
        dto.setBookingId(dt.getBooking().getBookingId());
        dto.setItemTitle(dt.getBooking().getProduct().getTitle());
        dto.setBorrowerName(dt.getBorrower().getFullName());
        dto.setOwnerName(dt.getOwner().getFullName());
        dto.setDepositAmount(dt.getDepositAmount());
        dto.setDeductedAmount(dt.getDeductedAmount());
        dto.setRefundedAmount(dt.getRefundedAmount());
        dto.setRefundStatus(dt.getRefundStatus());
        dto.setReason(dt.getReason());
        dto.setTransactionReference(dt.getTransactionReference());
        dto.setProcessedAt(dt.getProcessedAt());
        dto.setProposedRefundAmount(dt.getProposedRefundAmount());
        dto.setProposedDeductionAmount(dt.getProposedDeductionAmount());
        dto.setSettlementDate(dt.getSettlementDate());
        dto.setSettlementTime(dt.getSettlementTime());
        dto.setSettlementLocation(dt.getSettlementLocation());
        dto.setOwnerConfirmed(dt.isOwnerConfirmed());
        dto.setOwnerConfirmedAt(dt.getOwnerConfirmedAt());
        dto.setBorrowerConfirmed(dt.isBorrowerConfirmed());
        dto.setBorrowerConfirmedAt(dt.getBorrowerConfirmedAt());
        dto.setDisputed(dt.isDisputed());
        dto.setCreatedAt(dt.getCreatedAt());
        return dto;
    }

    public CommonDtos.NotificationDto toNotificationDto(Notification n) {
        CommonDtos.NotificationDto dto = new CommonDtos.NotificationDto();
        dto.setNotificationId(n.getNotificationId());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setNotificationType(n.getNotificationType());
        dto.setRead(n.isRead());
        dto.setReferenceId(n.getReferenceId());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }

    public CommonDtos.ReviewDto toReviewDto(Review r) {
        CommonDtos.ReviewDto dto = new CommonDtos.ReviewDto();
        dto.setReviewId(r.getReviewId());
        dto.setBookingId(r.getBooking().getBookingId());
        dto.setItemId(r.getItem() != null ? r.getItem().getProductId() : r.getBooking().getProduct().getProductId());
        dto.setProductTitle(r.getBooking().getProduct().getTitle());
        dto.setReviewerId(r.getReviewer().getUserId());
        dto.setReviewerName(r.getReviewer().getFullName());
        dto.setReviewerImage(r.getReviewer().getProfileImage());
        dto.setReviewedUserId(r.getReviewedUser().getUserId());
        dto.setReviewedUserName(r.getReviewedUser().getFullName());
        dto.setRating(r.getRating());
        dto.setComment(r.getComment());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    public CommonDtos.DisputeDto toDisputeDto(Dispute d) {
        CommonDtos.DisputeDto dto = new CommonDtos.DisputeDto();
        dto.setDisputeId(d.getDisputeId());
        dto.setBookingId(d.getBooking().getBookingId());
        dto.setProductTitle(d.getBooking().getProduct().getTitle());
        dto.setRaisedById(d.getRaisedBy().getUserId());
        dto.setRaisedByName(d.getRaisedBy().getFullName());
        dto.setOwnerName(d.getBooking().getOwner().getFullName());
        dto.setBorrowerName(d.getBooking().getBorrower().getFullName());
        dto.setReason(d.getReason());
        dto.setDescription(d.getDescription());
        dto.setEvidenceImage(d.getEvidenceImage());
        dto.setEvidenceList(d.getEvidenceList().stream().map(ev -> {
            CommonDtos.DisputeEvidenceDto ed = new CommonDtos.DisputeEvidenceDto();
            ed.setEvidenceId(ev.getEvidenceId());
            ed.setUploadedByName(ev.getUploadedBy().getFullName());
            ed.setFileUrl(ev.getFileUrl());
            ed.setCaption(ev.getCaption());
            ed.setUploadedAt(ev.getUploadedAt());
            return ed;
        }).toList());
        dto.setDisputeStatus(d.getDisputeStatus());
        dto.setAdminRemarks(d.getAdminRemarks());
        dto.setResolutionNotes(d.getResolutionNotes());
        dto.setRefundAdjustment(d.getRefundAdjustment());
        dto.setCreatedAt(d.getCreatedAt());
        dto.setResolvedAt(d.getResolvedAt());
        return dto;
    }

    public CommonDtos.LocationDto toLocationDto(Location loc) {
        CommonDtos.LocationDto dto = new CommonDtos.LocationDto();
        dto.setLocationId(loc.getLocationId());
        dto.setCity(loc.getCity());
        dto.setArea(loc.getArea());
        dto.setPincode(loc.getPincode());
        dto.setLatitude(loc.getLatitude());
        dto.setLongitude(loc.getLongitude());
        return dto;
    }

    public CommonDtos.MessageDto toMessageDto(Message m) {
        CommonDtos.MessageDto dto = new CommonDtos.MessageDto();
        dto.setMessageId(m.getMessageId());
        dto.setConversationId(m.getConversation().getConversationId());
        dto.setSenderId(m.getSender().getUserId());
        dto.setSenderName(m.getSender().getFullName());
        dto.setContent(m.getContent());
        dto.setRead(m.isRead());
        dto.setCreatedAt(m.getCreatedAt());
        return dto;
    }

    public CommonDtos.AuditLogDto toAuditLogDto(AuditLog log) {
        CommonDtos.AuditLogDto dto = new CommonDtos.AuditLogDto();
        dto.setLogId(log.getLogId());
        dto.setActorId(log.getActorId());
        dto.setActorEmail(log.getActorEmail());
        dto.setAction(log.getAction());
        dto.setTargetType(log.getTargetType());
        dto.setTargetId(log.getTargetId());
        dto.setDetails(log.getDetails());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }

    private List<String> parseHighlights(String highlights) {
        if (highlights == null || highlights.isBlank()) {
            return List.of("Clean & Well Maintained", "Verified Owner", "Local Meetup");
        }
        return Arrays.stream(highlights.split("[|\\n]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
