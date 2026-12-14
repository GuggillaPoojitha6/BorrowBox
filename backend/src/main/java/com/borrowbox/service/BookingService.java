package com.borrowbox.service;

import com.borrowbox.dto.BookingDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.*;
import com.borrowbox.enums.*;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ConflictException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.*;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingRequestRepository bookingRequestRepository;
    private final BookingStatusHistoryRepository statusHistoryRepository;
    private final PickupConditionReportRepository pickupReportRepository;
    private final ReturnConditionReportRepository returnReportRepository;
    private final PaymentTransactionRepository paymentRepository;
    private final DepositTransactionRepository depositRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final NotificationService notificationService;
    private final DtoMapper dtoMapper;

    public BookingService(
            BookingRepository bookingRepository,
            BookingRequestRepository bookingRequestRepository,
            BookingStatusHistoryRepository statusHistoryRepository,
            PickupConditionReportRepository pickupReportRepository,
            ReturnConditionReportRepository returnReportRepository,
            PaymentTransactionRepository paymentRepository,
            DepositTransactionRepository depositRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            AvailabilityService availabilityService,
            NotificationService notificationService,
            DtoMapper dtoMapper) {
        this.bookingRepository = bookingRepository;
        this.bookingRequestRepository = bookingRequestRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.pickupReportRepository = pickupReportRepository;
        this.returnReportRepository = returnReportRepository;
        this.paymentRepository = paymentRepository;
        this.depositRepository = depositRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.notificationService = notificationService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public BookingDtos.BookingDto createBookingRequest(BookingDtos.CreateBookingRequest request) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        User borrower = userRepository.findById(borrowerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        if (product.getStatus() != ProductStatus.ACTIVE || product.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException("This item is not currently available for booking");
        }
        if (product.getOwner().getUserId().equals(borrowerId)) {
            throw new BadRequestException("Owners cannot book their own items");
        }

        ProductDtos.AvailabilityCheckResponse check = availabilityService.evaluateAvailability(
                product, request.getStartDate(), request.getEndDate());
        if (!check.isAvailable()) {
            throw new ConflictException(check.getReason());
        }

        BookingRequest br = new BookingRequest();
        br.setItem(product);
        br.setOwner(product.getOwner());
        br.setBorrower(borrower);
        br.setStartDate(request.getStartDate());
        br.setEndDate(request.getEndDate());
        br.setRentalDays(check.getRentalDays());
        br.setPricingPeriod(check.getPricingPeriod());
        br.setUnitPrice(check.getUnitPrice());
        br.setRentalAmount(check.getRentalAmount());
        br.setPlatformFee(check.getPlatformFee());
        br.setSecurityDeposit(check.getSecurityDeposit());
        br.setTotalAmount(check.getTotalAmount());
        br.setBorrowerMessage(trimOrNull(request.getBorrowerMessage()));
        br.setRequestStatus(BookingStatus.PENDING);
        BookingRequest savedReq = bookingRequestRepository.save(br);

        Booking booking = new Booking();
        booking.setRequestId(savedReq.getRequestId());
        booking.setProduct(product);
        booking.setOwner(product.getOwner());
        booking.setBorrower(borrower);
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setRentalDays(check.getRentalDays());
        booking.setPricingPeriod(check.getPricingPeriod());
        booking.setUnitPrice(check.getUnitPrice());
        booking.setDailyRent(product.getDailyRent());
        booking.setRentalAmount(check.getRentalAmount());
        booking.setPlatformFee(check.getPlatformFee());
        booking.setSecurityDeposit(check.getSecurityDeposit());
        booking.setTotalRent(check.getRentalAmount());
        booking.setTotalAmount(check.getTotalAmount());
        booking.setBorrowerMessage(trimOrNull(request.getBorrowerMessage()));
        booking.setBookingStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, null, BookingStatus.PENDING, borrower, "Booking request submitted by borrower");

        notificationService.createNotification(
                product.getOwner(),
                "New Booking Request",
                borrower.getFullName() + " requested to rent \"" + product.getTitle() + "\" from "
                        + request.getStartDate() + " to " + request.getEndDate() + ".",
                NotificationType.BOOKING_REQUEST,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getMyRequests(BookingStatus status, int page, int size) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Booking> results = bookingRepository.findByBorrower(borrowerId, status, pageable);
        return toPagedBookings(results, borrowerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getOwnerRequests(BookingStatus status, int page, int size) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Booking> results = bookingRepository.findByOwner(ownerId, status, pageable);
        return toPagedBookings(results, ownerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getBookingHistory(BookingStatus status, String q, int page, int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Booking> results = bookingRepository.findHistoryForUser(userId, status, q, pageable);
        return toPagedBookings(results, userId);
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingDto getBookingById(Long bookingId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        boolean isParticipant = booking.getOwner().getUserId().equals(userId)
                || booking.getBorrower().getUserId().equals(userId)
                || SecurityUtils.isAdmin();
        if (!isParticipant) {
            throw new ForbiddenException("You do not have access to view this booking");
        }
        return dtoMapper.toBookingDto(booking, userId);
    }

    @Transactional
    public BookingDtos.BookingDto approveBooking(Long bookingId) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException("Only the item owner can approve this booking request");
        }
        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only pending booking requests can be approved");
        }

        // Pessimistic lock on item row to prevent concurrent double-booking approvals
        Product lockedProduct = productRepository.findByIdWithLock(booking.getProduct().getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        ProductDtos.AvailabilityCheckResponse check = availabilityService.evaluateAvailability(
                lockedProduct, booking.getStartDate(), booking.getEndDate());
        if (!check.isAvailable()) {
            throw new ConflictException("Cannot approve booking: " + check.getReason());
        }

        booking.setBookingStatus(BookingStatus.APPROVED);
        booking.setPickupCode("BB-" + String.format("%04d", (int) (booking.getBookingId() % 10000)));
        Booking saved = bookingRepository.save(booking);
        syncRequestStatus(saved, BookingStatus.APPROVED);
        recordHistory(saved, BookingStatus.PENDING, BookingStatus.APPROVED, booking.getOwner(),
                "Owner approved booking request; pickup details unlocked and deposit/payment obligation created.");

        // Record pending simulated payment & deposit ledger obligation
        if (paymentRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(saved.getBookingId()).isEmpty()) {
            PaymentTransaction pt = new PaymentTransaction();
            pt.setBooking(saved);
            pt.setPayer(saved.getBorrower());
            pt.setPayee(saved.getOwner());
            pt.setRentalAmount(saved.getRentalAmount());
            pt.setPlatformFee(saved.getPlatformFee());
            pt.setSecurityDeposit(saved.getSecurityDeposit());
            pt.setTotalAmount(saved.getTotalAmount());
            pt.setPaymentMethod("SIMULATED_LEDGER");
            pt.setPaymentStatus(PaymentStatus.PENDING);
            pt.setTransactionReference("BB-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            pt.setSimulated(true);
            pt.setNotes("Awaiting borrower confirmation in simulated MVP ledger (no real money charged).");
            paymentRepository.save(pt);
        }

        notificationService.createNotification(
                booking.getBorrower(),
                "Booking Approved",
                "Your booking request for \"" + lockedProduct.getTitle() + "\" ("
                        + booking.getStartDate() + " to " + booking.getEndDate()
                        + ") was approved! Confirm your simulated payment & deposit to lock pickup.",
                NotificationType.BOOKING_APPROVED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto confirmBooking(Long bookingId, BookingDtos.ConfirmPaymentRequest request) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException("Only the borrower can confirm this booking");
        }
        if (booking.getBookingStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException("Only approved bookings can be confirmed");
        }

        PaymentTransaction pt = paymentRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElseGet(() -> {
                    PaymentTransaction created = new PaymentTransaction();
                    created.setBooking(booking);
                    created.setPayer(booking.getBorrower());
                    created.setPayee(booking.getOwner());
                    created.setRentalAmount(booking.getRentalAmount());
                    created.setPlatformFee(booking.getPlatformFee());
                    created.setSecurityDeposit(booking.getSecurityDeposit());
                    created.setTotalAmount(booking.getTotalAmount());
                    created.setTransactionReference("BB-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    created.setSimulated(true);
                    return created;
                });

        pt.setPaymentMethod(request != null && request.getPaymentMethod() != null ? request.getPaymentMethod() : "SIMULATED_LEDGER");
        pt.setPaymentStatus(PaymentStatus.SIMULATED_PAID);
        pt.setNotes(request != null && request.getNotes() != null
                ? request.getNotes()
                : "Simulated MVP payment & refundable deposit recorded.");
        pt.setTransactionDate(Instant.now());
        paymentRepository.save(pt);

        if (depositRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId).isEmpty()) {
            DepositTransaction dt = new DepositTransaction();
            dt.setBooking(booking);
            dt.setBorrower(booking.getBorrower());
            dt.setOwner(booking.getOwner());
            dt.setDepositAmount(booking.getSecurityDeposit());
            dt.setDeductedAmount(BigDecimal.ZERO);
            dt.setRefundedAmount(BigDecimal.ZERO);
            dt.setRefundStatus(DepositRefundStatus.HELD);
            dt.setReason("Refundable security deposit held during rental period");
            dt.setTransactionReference("BB-DEP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            depositRepository.save(dt);
        }

        booking.setBookingStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, BookingStatus.APPROVED, BookingStatus.CONFIRMED, booking.getBorrower(),
                "Simulated payment and refundable deposit ledger confirmed.");

        notificationService.createNotification(
                booking.getOwner(),
                "Booking Confirmed",
                booking.getBorrower().getFullName() + " confirmed booking #" + saved.getBookingId()
                        + " for \"" + booking.getProduct().getTitle() + "\". Ready for pickup handover!",
                NotificationType.BOOKING_CONFIRMED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional
    public BookingDtos.BookingDto verifyPickup(Long bookingId, BookingDtos.PickupConditionRequest request) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException("Only the item owner can verify pickup handover");
        }
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Booking must be CONFIRMED before verifying pickup");
        }

        PickupConditionReport report = pickupReportRepository.findByBookingBookingId(bookingId)
                .orElse(new PickupConditionReport());
        report.setBooking(booking);
        report.setRecordedBy(booking.getOwner());
        report.setConditionNotes(request.getConditionNotes().trim());
        report.setPhotoUrls(trimOrNull(request.getPhotoUrls()));
        report.setHandoverVerified(true);
        pickupReportRepository.save(report);

        booking.setBookingStatus(BookingStatus.ACTIVE);
        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, BookingStatus.CONFIRMED, BookingStatus.ACTIVE, booking.getOwner(),
                "Pickup handover verified with condition report; rental is now ACTIVE.");

        notificationService.createNotification(
                booking.getBorrower(),
                "Rental Active",
                "Pickup verified for \"" + booking.getProduct().getTitle() + "\". Enjoy your rental!",
                NotificationType.BOOKING_ACTIVE,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto requestReturn(Long bookingId, BookingDtos.ReturnRequestDto request) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException("Only the borrower can request a return");
        }
        if (booking.getBookingStatus() != BookingStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE rentals can request return");
        }

        booking.setBookingStatus(BookingStatus.RETURN_REQUESTED);
        Booking saved = bookingRepository.save(booking);
        String note = request != null && request.getNotes() != null && !request.getNotes().isBlank()
                ? "Borrower requested return: " + request.getNotes().trim()
                : "Borrower initiated return handover.";
        recordHistory(saved, BookingStatus.ACTIVE, BookingStatus.RETURN_REQUESTED, booking.getBorrower(), note);

        notificationService.createNotification(
                booking.getOwner(),
                "Return Requested",
                booking.getBorrower().getFullName() + " requested return inspection for \""
                        + booking.getProduct().getTitle() + "\".",
                NotificationType.RETURN_REQUESTED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional
    public BookingDtos.BookingDto verifyReturn(Long bookingId, BookingDtos.VerifyReturnRequest request) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException("Only the item owner can verify the returned item");
        }
        if (booking.getBookingStatus() != BookingStatus.RETURN_REQUESTED
                && booking.getBookingStatus() != BookingStatus.ACTIVE) {
            throw new BadRequestException("Booking must be ACTIVE or RETURN_REQUESTED to verify return");
        }

        BigDecimal depositAmount = booking.getSecurityDeposit() != null ? booking.getSecurityDeposit() : BigDecimal.ZERO;
        BigDecimal deduction = request.isDamageFound() && request.getDeductionAmount() != null
                ? request.getDeductionAmount()
                : BigDecimal.ZERO;
        if (deduction.compareTo(depositAmount) > 0) {
            throw new BadRequestException("Deduction cannot exceed security deposit amount of ₹" + depositAmount);
        }

        ReturnConditionReport report = returnReportRepository.findByBookingBookingId(bookingId)
                .orElse(new ReturnConditionReport());
        report.setBooking(booking);
        report.setVerifiedBy(booking.getOwner());
        report.setConditionNotes(request.getConditionNotes().trim());
        report.setDamageFound(request.isDamageFound());
        report.setDeductionAmount(deduction);
        report.setPhotoUrls(trimOrNull(request.getPhotoUrls()));
        returnReportRepository.save(report);

        BookingStatus prev = booking.getBookingStatus();
        booking.setBookingStatus(BookingStatus.RETURNED);
        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, prev, BookingStatus.RETURNED, booking.getOwner(),
                "Owner verified returned item. " + (request.isDamageFound()
                        ? "Damage reported (deduction: ₹" + deduction + ")."
                        : "Returned in good condition."));

        // Update deposit refund status & auto-complete if no deduction or process refund
        DepositTransaction dt = depositRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElse(null);
        if (dt != null) {
            BigDecimal refunded = depositAmount.subtract(deduction).max(BigDecimal.ZERO);
            dt.setDeductedAmount(deduction);
            dt.setRefundedAmount(refunded);
            dt.setRefundStatus(deduction.compareTo(BigDecimal.ZERO) > 0
                    ? (refunded.compareTo(BigDecimal.ZERO) == 0 ? DepositRefundStatus.FORFEITED : DepositRefundStatus.PARTIAL_DEDUCTED)
                    : DepositRefundStatus.REFUNDED);
            dt.setReason(request.isDamageFound() ? request.getConditionNotes().trim() : "Full refundable deposit released");
            dt.setProcessedAt(Instant.now());
            depositRepository.save(dt);
        }

        saved.setBookingStatus(BookingStatus.COMPLETED);
        saved = bookingRepository.save(saved);
        recordHistory(saved, BookingStatus.RETURNED, BookingStatus.COMPLETED, booking.getOwner(),
                "Deposit settlement recorded and booking marked COMPLETED.");

        notificationService.createNotification(
                booking.getBorrower(),
                "Return Verified & Rental Completed",
                "Your return for \"" + booking.getProduct().getTitle()
                        + "\" was verified and deposit settlement was recorded. Leave a review!",
                NotificationType.BOOKING_COMPLETED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto rejectBooking(Long bookingId) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException("Only the item owner can reject this booking request");
        }
        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only pending booking requests can be rejected");
        }

        booking.setBookingStatus(BookingStatus.REJECTED);
        Booking saved = bookingRepository.save(booking);
        syncRequestStatus(saved, BookingStatus.REJECTED);
        recordHistory(saved, BookingStatus.PENDING, BookingStatus.REJECTED, booking.getOwner(), "Owner declined booking request");

        notificationService.createNotification(
                booking.getBorrower(),
                "Booking Rejected",
                "Your booking request for \"" + booking.getProduct().getTitle() + "\" ("
                        + booking.getStartDate() + " to " + booking.getEndDate() + ") was declined.",
                NotificationType.BOOKING_REJECTED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto cancelBooking(Long bookingId) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException("Only the borrower who created this booking can cancel it");
        }
        if (booking.getBookingStatus() != BookingStatus.PENDING && booking.getBookingStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException("Only pending or approved bookings can be cancelled before payment confirmation");
        }

        BookingStatus prev = booking.getBookingStatus();
        booking.setBookingStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);
        syncRequestStatus(saved, BookingStatus.CANCELLED);
        recordHistory(saved, prev, BookingStatus.CANCELLED, booking.getBorrower(), "Cancelled by borrower");

        notificationService.createNotification(
                booking.getOwner(),
                "Booking Cancelled",
                booking.getBorrower().getFullName() + " cancelled their booking for \""
                        + booking.getProduct().getTitle() + "\".",
                NotificationType.BOOKING_CANCELLED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional
    public BookingDtos.BookingDto completeBooking(Long bookingId) {
        Long ownerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException("Only the item owner can mark a rental as completed");
        }
        if (booking.getBookingStatus() != BookingStatus.RETURNED
                && booking.getBookingStatus() != BookingStatus.RETURN_REQUESTED
                && booking.getBookingStatus() != BookingStatus.ACTIVE
                && booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Booking cannot be completed from status: " + booking.getBookingStatus());
        }

        BookingStatus prev = booking.getBookingStatus();
        DepositTransaction dt = depositRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId).orElse(null);
        if (dt != null && dt.getRefundStatus() == DepositRefundStatus.HELD) {
            dt.setRefundedAmount(dt.getDepositAmount());
            dt.setDeductedAmount(BigDecimal.ZERO);
            dt.setRefundStatus(DepositRefundStatus.REFUNDED);
            dt.setReason("Full security deposit refunded upon completion");
            dt.setProcessedAt(Instant.now());
            depositRepository.save(dt);
        }

        booking.setBookingStatus(BookingStatus.COMPLETED);
        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, prev, BookingStatus.COMPLETED, booking.getOwner(), "Rental completed by owner");

        notificationService.createNotification(
                booking.getBorrower(),
                "Rental Completed",
                "Your rental of \"" + booking.getProduct().getTitle()
                        + "\" is now marked completed. You can leave a review!",
                NotificationType.BOOKING_COMPLETED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.PaymentTransactionDto> getMyPaymentTransactions() {
        Long userId = SecurityUtils.getCurrentUserId();
        return paymentRepository.findByPayerUserIdOrPayeeUserIdOrderByCreatedAtDesc(userId, userId)
                .stream().map(dtoMapper::toPaymentDto).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.DepositTransactionDto> getMyDepositTransactions() {
        Long userId = SecurityUtils.getCurrentUserId();
        return depositRepository.findByBorrowerUserIdOrOwnerUserIdOrderByCreatedAtDesc(userId, userId)
                .stream().map(dtoMapper::toDepositDto).toList();
    }

    private void syncRequestStatus(Booking booking, BookingStatus status) {
        if (booking.getRequestId() != null) {
            bookingRequestRepository.findById(booking.getRequestId()).ifPresent(req -> {
                req.setRequestStatus(status);
                bookingRequestRepository.save(req);
            });
        }
    }

    private void recordHistory(Booking booking, BookingStatus from, BookingStatus to, User actor, String notes) {
        BookingStatusHistory h = new BookingStatusHistory();
        h.setBooking(booking);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(actor);
        h.setNotes(notes);
        statusHistoryRepository.save(h);
    }

    private ProductDtos.PagedResponse<BookingDtos.BookingDto> toPagedBookings(Page<Booking> results, Long currentUserId) {
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(b -> dtoMapper.toBookingDto(b, currentUserId)).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
