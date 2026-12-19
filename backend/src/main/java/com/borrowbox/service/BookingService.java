
package com.borrowbox.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.borrowbox.dto.BookingDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Booking;
import com.borrowbox.entity.BookingRequest;
import com.borrowbox.entity.BookingStatusHistory;
import com.borrowbox.entity.DepositTransaction;
import com.borrowbox.entity.PaymentTransaction;
import com.borrowbox.entity.PickupConditionReport;
import com.borrowbox.entity.Product;
import com.borrowbox.entity.ReturnConditionReport;
import com.borrowbox.entity.User;
import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.NotificationType;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ConflictException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.BookingRequestRepository;
import com.borrowbox.repository.BookingStatusHistoryRepository;
import com.borrowbox.repository.DepositTransactionRepository;
import com.borrowbox.repository.PaymentTransactionRepository;
import com.borrowbox.repository.PickupConditionReportRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.repository.ReturnConditionReportRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;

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
    public BookingDtos.BookingDto createBookingRequest(
            BookingDtos.CreateBookingRequest request) {

        Long borrowerId = SecurityUtils.getCurrentUserId();

        User borrower = userRepository.findById(borrowerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        if (product.getStatus() != ProductStatus.ACTIVE
                || product.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException(
                    "This item is not currently available for booking");
        }

        if (product.getOwner().getUserId().equals(borrowerId)) {
            throw new BadRequestException("Owners cannot book their own items");
        }

        ProductDtos.AvailabilityCheckResponse check =
                availabilityService.evaluateAvailability(
                        product,
                        request.getStartDate(),
                        request.getEndDate()
                );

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

        recordHistory(
                saved,
                null,
                BookingStatus.PENDING,
                borrower,
                "Booking request submitted by borrower."
        );

        notificationService.createNotification(
                product.getOwner(),
                "New Booking Request",
                borrower.getFullName() + " requested to rent \""
                        + product.getTitle() + "\" from "
                        + request.getStartDate() + " to "
                        + request.getEndDate() + ".",
                NotificationType.BOOKING_REQUEST,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getMyRequests(
            BookingStatus status, int page, int size) {

        Long borrowerId = SecurityUtils.getCurrentUserId();

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 50)
        );

        Page<Booking> results =
                bookingRepository.findByBorrower(borrowerId, status, pageable);

        return toPagedBookings(results, borrowerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getOwnerRequests(
            BookingStatus status, int page, int size) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 50)
        );

        Page<Booking> results =
                bookingRepository.findByOwner(ownerId, status, pageable);

        return toPagedBookings(results, ownerId);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<BookingDtos.BookingDto> getBookingHistory(
            BookingStatus status, String q, int page, int size) {

        Long userId = SecurityUtils.getCurrentUserId();

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 50)
        );

        Page<Booking> results =
                bookingRepository.findHistoryForUser(
                        userId, status, q, pageable
                );

        return toPagedBookings(results, userId);
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingDto getBookingById(Long bookingId) {

        Long userId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isParticipant =
                booking.getOwner().getUserId().equals(userId)
                || booking.getBorrower().getUserId().equals(userId)
                || SecurityUtils.isAdmin();

        if (!isParticipant) {
            throw new ForbiddenException(
                    "You do not have access to view this booking"
            );
        }

        return dtoMapper.toBookingDto(booking, userId);
    }

    @Transactional
    public BookingDtos.BookingDto approveBooking(Long bookingId) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException(
                    "Only the item owner can approve this booking request"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BadRequestException(
                    "Only pending booking requests can be approved"
            );
        }

        // Lock the item while checking availability.
        Product lockedProduct = productRepository
                .findByIdWithLock(booking.getProduct().getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        ProductDtos.AvailabilityCheckResponse check =
                availabilityService.evaluateAvailability(
                        lockedProduct,
                        booking.getStartDate(),
                        booking.getEndDate()
                );

        if (!check.isAvailable()) {
            throw new ConflictException(
                    "Cannot approve booking: " + check.getReason()
            );
        }

        booking.setBookingStatus(BookingStatus.APPROVED);
        booking.setPickupCode(
                "BB-" + String.format(
                        "%04d",
                        (int) (booking.getBookingId() % 10000)
                )
        );

        Booking saved = bookingRepository.save(booking);

        syncRequestStatus(saved, BookingStatus.APPROVED);

        recordHistory(
                saved,
                BookingStatus.PENDING,
                BookingStatus.APPROVED,
                booking.getOwner(),
                "Owner approved the booking. Awaiting manual exchange confirmation from both parties."
        );

        // Create a pending manual-exchange ledger record.
        // PENDING does not mean that money has been received.
        if (paymentRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(
                        saved.getBookingId()
                ).isEmpty()) {

            PaymentTransaction payment = new PaymentTransaction();

            payment.setBooking(saved);
            payment.setPayer(saved.getBorrower());
            payment.setPayee(saved.getOwner());
            payment.setRentalAmount(saved.getRentalAmount());
            payment.setPlatformFee(saved.getPlatformFee());
            payment.setSecurityDeposit(saved.getSecurityDeposit());
            payment.setTotalAmount(saved.getTotalAmount());
            payment.setPaymentMethod("MANUAL");
            payment.setPaymentStatus(PaymentStatus.PENDING);

            payment.setTransactionReference(
                    "BB-PAY-" + UUID.randomUUID()
                            .toString()
                            .substring(0, 8)
                            .toUpperCase()
            );

            payment.setSimulated(false);
            payment.setNotes(
                    "Manual exchange pending. Awaiting borrower report."
            );

            paymentRepository.save(payment);
        }

        notificationService.createNotification(
                booking.getBorrower(),
                "Booking Approved",
                "Your booking request for \""
                        + lockedProduct.getTitle()
                        + "\" was approved. Arrange the manual exchange "
                        + "with the owner and report it in BorrowBox.",
                NotificationType.BOOKING_APPROVED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    /**
     * Borrower reports that the manual money exchange has taken place.
     * This does not confirm the payment or unlock pickup.
     */
    @Transactional
    public BookingDtos.BookingDto confirmBooking(
            Long bookingId,
            BookingDtos.ConfirmPaymentRequest request) {

        Long borrowerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException(
                    "Only the borrower can report the manual exchange"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(
                    "Only approved bookings can report the manual exchange"
            );
        }

        PaymentTransaction payment = paymentRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment ledger record not found"
                ));

        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException(
                    "Manual exchange has already been reported or confirmed"
            );
        }

        payment.setPaymentMethod("MANUAL");
        payment.setPaymentStatus(PaymentStatus.BORROWER_REPORTED);
        payment.setSimulated(false);

        Instant now = Instant.now();
        User reporter = userRepository.findById(borrowerId).orElse(booking.getBorrower());
        BigDecimal reportedAmount = (request != null && request.getAmountReported() != null)
                ? request.getAmountReported()
                : booking.getTotalAmount();
        if (reportedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Reported exchange amount cannot be negative");
        }

        payment.setAmountReported(reportedAmount);
        payment.setExchangeDate(request != null && request.getExchangeDate() != null ? request.getExchangeDate() : LocalDate.now());
        payment.setExchangeTime(request != null ? trimOrNull(request.getExchangeTime()) : null);
        payment.setExchangeLocation(request != null ? trimOrNull(request.getExchangeLocation()) : null);
        payment.setExchangeType(request != null && trimOrNull(request.getExchangeType()) != null
                ? trimOrNull(request.getExchangeType())
                : "MANUAL_MEETUP");
        payment.setReportedBy(reporter);
        payment.setReportedAt(now);

        payment.setNotes(
                request != null
                        && request.getNotes() != null
                        && !request.getNotes().isBlank()
                        ? request.getNotes().trim()
                        : "Borrower reports that the manual exchange has taken place. Awaiting owner acknowledgement."
        );

        paymentRepository.save(payment);

        recordHistory(
                booking,
                BookingStatus.APPROVED,
                BookingStatus.APPROVED,
                reporter,
                "Borrower reported manual exchange of ₹" + reportedAmount
                        + (payment.getExchangeLocation() != null ? " at " + payment.getExchangeLocation() : "")
                        + ". Awaiting owner verification."
        );

        notificationService.createNotification(
                booking.getOwner(),
                "Manual Exchange Reported",
                booking.getBorrower().getFullName()
                        + " reported the manual exchange for booking #"
                        + bookingId
                        + ". Please verify receipt and acknowledge it.",
                NotificationType.BOOKING_CONFIRMED,
                bookingId
        );

        // Booking remains APPROVED until the owner acknowledges receipt.
        return dtoMapper.toBookingDto(booking, borrowerId);
    }

    /**
     * Owner acknowledges receipt of the manual exchange.
     * Only after this acknowledgement does the booking become CONFIRMED.
     */
    @Transactional
    public BookingDtos.BookingDto acknowledgeManualExchange(Long bookingId) {
        return acknowledgeManualExchange(bookingId, null);
    }

    @Transactional
    public BookingDtos.BookingDto acknowledgeManualExchange(
            Long bookingId,
            BookingDtos.AcknowledgeExchangeRequest request) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException(
                    "Only the item owner can acknowledge the manual exchange"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(
                    "Booking must be APPROVED before exchange acknowledgement"
            );
        }

        PaymentTransaction payment = paymentRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment ledger record not found"
                ));

        if (payment.getPaymentStatus() != PaymentStatus.BORROWER_REPORTED) {
            throw new BadRequestException(
                    "Borrower must report the manual exchange before owner acknowledgement"
            );
        }

        Instant now = Instant.now();
        BigDecimal confirmedAmount = (request != null && request.getConfirmedAmount() != null)
                ? request.getConfirmedAmount()
                : (payment.getAmountReported() != null ? payment.getAmountReported() : booking.getTotalAmount());
        if (confirmedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Confirmed amount cannot be negative");
        }

        String ackNotes = (request != null && trimOrNull(request.getNotes()) != null)
                ? trimOrNull(request.getNotes())
                : "Owner verified receipt of manual exchange of ₹" + confirmedAmount + ".";

        payment.setPaymentStatus(PaymentStatus.CONFIRMED);
        payment.setPaymentMethod("MANUAL");
        payment.setSimulated(false);
        payment.setConfirmedAmount(confirmedAmount);
        payment.setOwnerAcknowledgementNotes(ackNotes);
        payment.setAcknowledgedBy(booking.getOwner());
        payment.setAcknowledgedAt(now);
        if (request != null && trimOrNull(request.getExchangeReference()) != null) {
            payment.setTransactionReference(trimOrNull(request.getExchangeReference()));
        }
        payment.setNotes(
                "Borrower reported ₹" + (payment.getAmountReported() != null ? payment.getAmountReported() : confirmedAmount)
                        + " and owner acknowledged ₹" + confirmedAmount
                        + ". Manual ledger record verified by both parties."
        );
        payment.setTransactionDate(now);

        paymentRepository.save(payment);

        // Create the deposit ledger only after both parties acknowledge.
        if (depositRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .isEmpty()) {

            DepositTransaction deposit = new DepositTransaction();

            deposit.setBooking(booking);
            deposit.setBorrower(booking.getBorrower());
            deposit.setOwner(booking.getOwner());
            deposit.setDepositAmount(booking.getSecurityDeposit());
            deposit.setDeductedAmount(BigDecimal.ZERO);
            deposit.setRefundedAmount(BigDecimal.ZERO);
            deposit.setProposedDeductionAmount(BigDecimal.ZERO);
            deposit.setProposedRefundAmount(booking.getSecurityDeposit());
            deposit.setRefundStatus(DepositRefundStatus.HELD);
            deposit.setReason(
                    "Manual deposit exchange acknowledged by both parties. Deposit is recorded as held in the ledger."
            );

            deposit.setTransactionReference(
                    "BB-DEP-" + UUID.randomUUID()
                            .toString()
                            .substring(0, 8)
                            .toUpperCase()
            );

            depositRepository.save(deposit);
        }

        booking.setBookingStatus(BookingStatus.CONFIRMED);

        Booking saved = bookingRepository.save(booking);

        recordHistory(
                saved,
                BookingStatus.APPROVED,
                BookingStatus.CONFIRMED,
                booking.getOwner(),
                "Owner acknowledged receipt of ₹" + confirmedAmount + ". Pickup is now permitted."
        );

        notificationService.createNotification(
                booking.getBorrower(),
                "Booking Confirmed",
                "The owner acknowledged receipt for booking #"
                        + bookingId
                        + ". You can now proceed with pickup handover.",
                NotificationType.BOOKING_CONFIRMED,
                bookingId
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto verifyPickup(
            Long bookingId,
            BookingDtos.PickupConditionRequest request) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException(
                    "Only the item owner can verify pickup handover"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException(
                    "Booking must be CONFIRMED before verifying pickup"
            );
        }

        if (request == null || trimOrNull(request.getConditionNotes()) == null) {
            throw new BadRequestException(
                    "Pickup condition notes are required"
            );
        }

        if (trimOrNull(request.getPickupCode()) != null
                && booking.getPickupCode() != null
                && !booking.getPickupCode().equalsIgnoreCase(request.getPickupCode().trim())) {
            throw new BadRequestException("Invalid pickup handover verification code");
        }

        Instant now = Instant.now();
        PickupConditionReport report =
                pickupReportRepository.findByBookingBookingId(bookingId)
                        .orElse(new PickupConditionReport());

        report.setBooking(booking);
        report.setRecordedBy(booking.getOwner());
        report.setConditionNotes(request.getConditionNotes().trim());
        report.setPhotoUrls(trimOrNull(request.getPhotoUrls()));
        report.setPickupDate(request.getPickupDate() != null ? request.getPickupDate() : LocalDate.now());
        report.setPickupTime(trimOrNull(request.getPickupTime()));
        report.setMeetingLocation(trimOrNull(request.getMeetingLocation()));
        report.setOwnerConfirmed(true);
        report.setOwnerConfirmedAt(now);
        report.setHandoverVerified(true);

        pickupReportRepository.save(report);

        booking.setBookingStatus(BookingStatus.ACTIVE);

        Booking saved = bookingRepository.save(booking);

        recordHistory(
                saved,
                BookingStatus.CONFIRMED,
                BookingStatus.ACTIVE,
                booking.getOwner(),
                "Pickup handover verified"
                        + (report.getMeetingLocation() != null ? " at " + report.getMeetingLocation() : "")
                        + ". Rental is now ACTIVE."
        );

        notificationService.createNotification(
                booking.getBorrower(),
                "Rental Active",
                "Pickup verified for \""
                        + booking.getProduct().getTitle()
                        + "\". Enjoy your rental!",
                NotificationType.BOOKING_ACTIVE,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto confirmPickup(
            Long bookingId,
            BookingDtos.ConfirmPickupRequest request) {

        Long userId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isBorrower = booking.getBorrower().getUserId().equals(userId);
        boolean isOwner = booking.getOwner().getUserId().equals(userId);
        if (!isBorrower && !isOwner) {
            throw new ForbiddenException("Only booking participants can confirm pickup");
        }

        if (booking.getBookingStatus() != BookingStatus.CONFIRMED
                && booking.getBookingStatus() != BookingStatus.ACTIVE) {
            throw new BadRequestException("Pickup confirmation is only permitted after booking is CONFIRMED");
        }

        if (request != null && trimOrNull(request.getPickupCode()) != null
                && booking.getPickupCode() != null
                && !booking.getPickupCode().equalsIgnoreCase(request.getPickupCode().trim())) {
            throw new BadRequestException("Invalid pickup handover verification code");
        }

        Instant now = Instant.now();
        PickupConditionReport report = pickupReportRepository.findByBookingBookingId(bookingId)
                .orElse(new PickupConditionReport());
        if (report.getReportId() == null) {
            report.setBooking(booking);
            report.setRecordedBy(isOwner ? booking.getOwner() : booking.getBorrower());
            String initialNotes = (request != null && trimOrNull(request.getNotes()) != null)
                    ? trimOrNull(request.getNotes())
                    : "Physical pickup handover confirmed by participant.";
            report.setConditionNotes(initialNotes);
        }

        if (request != null) {
            if (request.getPickupDate() != null) report.setPickupDate(request.getPickupDate());
            if (trimOrNull(request.getPickupTime()) != null) report.setPickupTime(trimOrNull(request.getPickupTime()));
            if (trimOrNull(request.getMeetingLocation()) != null) report.setMeetingLocation(trimOrNull(request.getMeetingLocation()));
        }

        if (isBorrower) {
            report.setBorrowerConfirmed(true);
            report.setBorrowerConfirmedAt(now);
        } else {
            report.setOwnerConfirmed(true);
            report.setOwnerConfirmedAt(now);
            report.setHandoverVerified(true);
        }

        pickupReportRepository.save(report);

        if (report.isOwnerConfirmed() && booking.getBookingStatus() == BookingStatus.CONFIRMED) {
            booking.setBookingStatus(BookingStatus.ACTIVE);
            bookingRepository.save(booking);
        }

        User actor = isOwner ? booking.getOwner() : booking.getBorrower();
        User target = isOwner ? booking.getBorrower() : booking.getOwner();
        recordHistory(
                booking,
                booking.getBookingStatus(),
                booking.getBookingStatus(),
                actor,
                (isBorrower ? "Borrower" : "Owner") + " confirmed physical pickup handover details."
        );

        notificationService.createNotification(
                target,
                "Pickup Confirmed",
                actor.getFullName() + " confirmed pickup handover for \"" + booking.getProduct().getTitle() + "\".",
                NotificationType.BOOKING_ACTIVE,
                bookingId
        );

        return dtoMapper.toBookingDto(booking, userId);
    }

    @Transactional
    public BookingDtos.BookingDto requestReturn(
            Long bookingId,
            BookingDtos.ReturnRequestDto request) {

        Long borrowerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException(
                    "Only the borrower can request a return"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.ACTIVE) {
            throw new BadRequestException(
                    "Only ACTIVE rentals can request return"
            );
        }

        Instant now = Instant.now();
        booking.setBookingStatus(BookingStatus.RETURN_REQUESTED);
        booking.setReturnRequestedAt(now);
        if (request != null) {
            booking.setProposedReturnDate(request.getProposedReturnDate());
            booking.setProposedReturnTime(trimOrNull(request.getProposedReturnTime()));
            booking.setProposedReturnLocation(trimOrNull(request.getProposedReturnLocation()));
        }

        Booking saved = bookingRepository.save(booking);

        String note = request != null
                && request.getNotes() != null
                && !request.getNotes().isBlank()
                ? "Borrower requested return: " + request.getNotes().trim()
                : "Borrower initiated return handover.";

        recordHistory(
                saved,
                BookingStatus.ACTIVE,
                BookingStatus.RETURN_REQUESTED,
                booking.getBorrower(),
                note
        );

        notificationService.createNotification(
                booking.getOwner(),
                "Return Requested",
                booking.getBorrower().getFullName()
                        + " requested return inspection for \""
                        + booking.getProduct().getTitle() + "\".",
                NotificationType.RETURN_REQUESTED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, borrowerId);
    }

    @Transactional
    public BookingDtos.BookingDto verifyReturn(
            Long bookingId,
            BookingDtos.VerifyReturnRequest request) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException(
                    "Only the item owner can verify the returned item"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.RETURN_REQUESTED
                && booking.getBookingStatus() != BookingStatus.ACTIVE) {
            throw new BadRequestException(
                    "Booking must be ACTIVE or RETURN_REQUESTED to verify return"
            );
        }

        if (request == null || trimOrNull(request.getConditionNotes()) == null) {
            throw new BadRequestException(
                    "Return condition notes are required"
            );
        }

        BigDecimal depositAmount = booking.getSecurityDeposit() != null
                ? booking.getSecurityDeposit()
                : BigDecimal.ZERO;

        BigDecimal deduction = request.isDamageFound()
                && request.getDeductionAmount() != null
                ? request.getDeductionAmount()
                : BigDecimal.ZERO;

        if (deduction.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException(
                    "Deduction amount cannot be negative"
            );
        }

        if (deduction.compareTo(depositAmount) > 0) {
            throw new BadRequestException(
                    "Deduction cannot exceed security deposit amount of ₹"
                            + depositAmount
            );
        }

        Instant now = Instant.now();
        ReturnConditionReport report =
                returnReportRepository.findByBookingBookingId(bookingId)
                        .orElse(new ReturnConditionReport());

        report.setBooking(booking);
        report.setVerifiedBy(booking.getOwner());
        report.setConditionNotes(request.getConditionNotes().trim());
        report.setItemCondition(trimOrNull(request.getItemCondition()) != null ? trimOrNull(request.getItemCondition()) : "GOOD");
        report.setReturnDate(request.getReturnDate() != null ? request.getReturnDate() : LocalDate.now());
        report.setReturnTime(trimOrNull(request.getReturnTime()));
        report.setReturnLocation(trimOrNull(request.getReturnLocation()));
        report.setDamageFound(request.isDamageFound());
        report.setDeductionAmount(deduction);
        report.setPhotoUrls(trimOrNull(request.getPhotoUrls()));
        report.setOwnerConfirmed(true);
        report.setOwnerConfirmedAt(now);

        returnReportRepository.save(report);

        BookingStatus previousStatus = booking.getBookingStatus();

        booking.setBookingStatus(BookingStatus.RETURNED);

        Booking saved = bookingRepository.save(booking);

        recordHistory(
                saved,
                previousStatus,
                BookingStatus.RETURNED,
                booking.getOwner(),
                "Owner inspected and verified the returned item. "
                        + (request.isDamageFound()
                        ? "Proposed damage deduction: ₹" + deduction + "."
                        : "No damage reported.")
        );

        DepositTransaction deposit = depositRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElse(null);

        if (deposit != null) {
            deposit.setRefundStatus(DepositRefundStatus.REFUND_PENDING);
            deposit.setProposedDeductionAmount(deduction);
            deposit.setProposedRefundAmount(depositAmount.subtract(deduction).max(BigDecimal.ZERO));

            deposit.setReason(
                    request.isDamageFound()
                            ? "Return inspected. Owner proposed a deduction of ₹"
                                    + deduction
                                    + ". Manual settlement confirmation from both parties is pending."
                            : "Return inspected. Manual deposit refund settlement is pending confirmation from both parties."
            );

            depositRepository.save(deposit);
        }

        notificationService.createNotification(
                booking.getBorrower(),
                "Return Verified",
                "Your return for \""
                        + booking.getProduct().getTitle()
                        + "\" was inspected. "
                        + (request.isDamageFound()
                        ? "The owner proposed a deduction of ₹"
                                + deduction + ". "
                        : "No damage was reported. ")
                        + "Please confirm manual deposit settlement once settled.",
                NotificationType.RETURN_VERIFIED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional
    public BookingDtos.BookingDto confirmReturnByBorrower(Long bookingId) {
        Long borrowerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!booking.getBorrower().getUserId().equals(borrowerId)) {
            throw new ForbiddenException("Only the borrower can confirm the return inspection");
        }
        if (booking.getBookingStatus() != BookingStatus.RETURNED) {
            throw new BadRequestException("Return confirmation is available after owner return inspection");
        }
        ReturnConditionReport report = returnReportRepository.findByBookingBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Return inspection report not found"));
        report.setBorrowerConfirmed(true);
        report.setBorrowerConfirmedAt(Instant.now());
        returnReportRepository.save(report);

        recordHistory(booking, BookingStatus.RETURNED, BookingStatus.RETURNED, booking.getBorrower(),
                "Borrower acknowledged the return inspection record.");
        return dtoMapper.toBookingDto(booking, borrowerId);
    }

    @Transactional
    public BookingDtos.BookingDto settleDeposit(
            Long bookingId,
            BookingDtos.SettleDepositRequest request) {

        Long userId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isOwner = booking.getOwner().getUserId().equals(userId);
        boolean isBorrower = booking.getBorrower().getUserId().equals(userId);
        if (!isOwner && !isBorrower) {
            throw new ForbiddenException("Only booking participants can confirm deposit settlement");
        }

        if (booking.getBookingStatus() != BookingStatus.RETURNED) {
            throw new BadRequestException("Deposit settlement is available only after return inspection (RETURNED)");
        }

        DepositTransaction deposit = depositRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Deposit ledger record not found"));

        Instant now = Instant.now();
        String outcome = request != null && trimOrNull(request.getSettlementOutcome()) != null
                ? trimOrNull(request.getSettlementOutcome()).toUpperCase()
                : "FULL_REFUND";

        if ("DISPUTED".equals(outcome)) {
            deposit.setDisputed(true);
            deposit.setReason(request != null && trimOrNull(request.getReason()) != null
                    ? trimOrNull(request.getReason())
                    : "Deposit settlement disputed during return settlement.");
            depositRepository.save(deposit);

            booking.setBookingStatus(BookingStatus.DISPUTED);
            bookingRepository.save(booking);

            User actor = isOwner ? booking.getOwner() : booking.getBorrower();
            User target = isOwner ? booking.getBorrower() : booking.getOwner();
            recordHistory(booking, BookingStatus.RETURNED, BookingStatus.DISPUTED, actor,
                    "Deposit settlement marked DISPUTED: " + deposit.getReason());
            notificationService.createNotification(
                    target,
                    "Deposit Settlement Disputed",
                    actor.getFullName() + " marked the security deposit settlement for booking #" + bookingId + " as disputed.",
                    NotificationType.DISPUTE_UPDATE,
                    bookingId
            );
            return dtoMapper.toBookingDto(booking, userId);
        }

        BigDecimal totalDeposit = deposit.getDepositAmount() != null ? deposit.getDepositAmount() : BigDecimal.ZERO;
        BigDecimal requestedDeduction = deposit.getProposedDeductionAmount() != null ? deposit.getProposedDeductionAmount() : BigDecimal.ZERO;
        if (request != null && request.getDeductionAmount() != null) {
            requestedDeduction = request.getDeductionAmount();
        } else if (request != null && request.getRefundAmount() != null) {
            requestedDeduction = totalDeposit.subtract(request.getRefundAmount());
        } else if ("FULL_REFUND".equals(outcome) && request != null && request.getSettlementOutcome() != null) {
            requestedDeduction = BigDecimal.ZERO;
        }

        if (requestedDeduction.compareTo(BigDecimal.ZERO) < 0 || requestedDeduction.compareTo(totalDeposit) > 0) {
            throw new BadRequestException("Deduction must be between ₹0 and ₹" + totalDeposit);
        }
        BigDecimal requestedRefund = totalDeposit.subtract(requestedDeduction).max(BigDecimal.ZERO);
        if (request != null && request.getRefundAmount() != null
                && request.getRefundAmount().compareTo(requestedRefund) != 0
                && request.getDeductionAmount() != null) {
            throw new BadRequestException("Refund amount plus deduction must equal security deposit ₹" + totalDeposit);
        }

        if ((deposit.isOwnerConfirmed() || deposit.isBorrowerConfirmed())
                && deposit.getProposedDeductionAmount() != null
                && deposit.getProposedDeductionAmount().compareTo(requestedDeduction) != 0
                && ((isOwner && deposit.isBorrowerConfirmed()) || (isBorrower && deposit.isOwnerConfirmed()))) {
            throw new ConflictException(
                    "Settlement figures do not match the counterparty's proposed deduction of ₹"
                            + deposit.getProposedDeductionAmount() + ". Please align or mark as DISPUTED."
            );
        }

        deposit.setProposedDeductionAmount(requestedDeduction);
        deposit.setProposedRefundAmount(requestedRefund);
        deposit.setDisputed(false);
        if (request != null) {
            if (request.getSettlementDate() != null) deposit.setSettlementDate(request.getSettlementDate());
            else if (deposit.getSettlementDate() == null) deposit.setSettlementDate(LocalDate.now());
            if (trimOrNull(request.getSettlementTime()) != null) deposit.setSettlementTime(trimOrNull(request.getSettlementTime()));
            if (trimOrNull(request.getSettlementLocation()) != null) deposit.setSettlementLocation(trimOrNull(request.getSettlementLocation()));
            if (trimOrNull(request.getReason()) != null) deposit.setReason(trimOrNull(request.getReason()));
        } else if (deposit.getSettlementDate() == null) {
            deposit.setSettlementDate(LocalDate.now());
        }

        if (isOwner) {
            deposit.setOwnerConfirmed(true);
            deposit.setOwnerConfirmedAt(now);
        } else {
            deposit.setBorrowerConfirmed(true);
            deposit.setBorrowerConfirmedAt(now);
        }

        if (deposit.isOwnerConfirmed() && deposit.isBorrowerConfirmed()) {
            deposit.setDeductedAmount(requestedDeduction);
            deposit.setRefundedAmount(requestedRefund);
            deposit.setProcessedAt(now);
            if (requestedDeduction.compareTo(BigDecimal.ZERO) == 0) {
                deposit.setRefundStatus(DepositRefundStatus.REFUNDED);
            } else if (requestedRefund.compareTo(BigDecimal.ZERO) == 0) {
                deposit.setRefundStatus(DepositRefundStatus.FORFEITED);
            } else {
                deposit.setRefundStatus(DepositRefundStatus.PARTIAL_DEDUCTED);
            }
            if (trimOrNull(deposit.getReason()) == null) {
                deposit.setReason("Both parties confirmed manual deposit settlement (Refunded ₹"
                        + requestedRefund + ", Deducted ₹" + requestedDeduction + ").");
            }
        }

        depositRepository.save(deposit);

        User actor = isOwner ? booking.getOwner() : booking.getBorrower();
        User target = isOwner ? booking.getBorrower() : booking.getOwner();
        recordHistory(booking, BookingStatus.RETURNED, BookingStatus.RETURNED, actor,
                (isOwner ? "Owner" : "Borrower") + " confirmed manual deposit settlement (Refund ₹"
                        + requestedRefund + ", Deduction ₹" + requestedDeduction + ").");

        notificationService.createNotification(
                target,
                deposit.isOwnerConfirmed() && deposit.isBorrowerConfirmed()
                        ? "Deposit Settlement Confirmed"
                        : "Deposit Settlement Awaiting Your Confirmation",
                actor.getFullName() + " confirmed manual deposit settlement for booking #" + bookingId
                        + " (Refund ₹" + requestedRefund + ", Deduction ₹" + requestedDeduction + ").",
                NotificationType.DEPOSIT_REFUNDED,
                bookingId
        );

        return dtoMapper.toBookingDto(booking, userId);
    }

    @Transactional
    public BookingDtos.BookingDto rejectBooking(Long bookingId) {

        Long ownerId = SecurityUtils.getCurrentUserId();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getOwner().getUserId().equals(ownerId)) {
            throw new ForbiddenException(
                    "Only the item owner can reject this booking request"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BadRequestException(
                    "Only pending booking requests can be rejected"
            );
        }

        booking.setBookingStatus(BookingStatus.REJECTED);

        Booking saved = bookingRepository.save(booking);

        syncRequestStatus(saved, BookingStatus.REJECTED);

        recordHistory(
                saved,
                BookingStatus.PENDING,
                BookingStatus.REJECTED,
                booking.getOwner(),
                "Owner declined booking request."
        );

        notificationService.createNotification(
                booking.getBorrower(),
                "Booking Rejected",
                "Your booking request for \""
                        + booking.getProduct().getTitle()
                        + "\" ("
                        + booking.getStartDate() + " to "
                        + booking.getEndDate()
                        + ") was declined.",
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
            throw new ForbiddenException(
                    "Only the borrower who created this booking can cancel it"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.PENDING
                && booking.getBookingStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(
                    "Only pending or approved bookings can be cancelled"
            );
        }

        // An approved booking can be cancelled only before the borrower
        // reports the manual exchange.
        if (booking.getBookingStatus() == BookingStatus.APPROVED) {
            PaymentTransaction payment = paymentRepository
                    .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                    .orElse(null);

            if (payment != null
                    && payment.getPaymentStatus() != PaymentStatus.PENDING) {
                throw new BadRequestException(
                        "This booking cannot be cancelled after the manual exchange has been reported"
                );
            }

            if (payment != null) {
                payment.setPaymentStatus(PaymentStatus.CANCELLED);
                payment.setNotes(
                        "Booking cancelled before manual exchange confirmation."
                );
                paymentRepository.save(payment);
            }
        }

        BookingStatus previousStatus = booking.getBookingStatus();

        booking.setBookingStatus(BookingStatus.CANCELLED);

        Booking saved = bookingRepository.save(booking);

        syncRequestStatus(saved, BookingStatus.CANCELLED);

        recordHistory(
                saved,
                previousStatus,
                BookingStatus.CANCELLED,
                booking.getBorrower(),
                "Cancelled by borrower before manual exchange confirmation."
        );

        notificationService.createNotification(
                booking.getOwner(),
                "Booking Cancelled",
                booking.getBorrower().getFullName()
                        + " cancelled their booking for \""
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
            throw new ForbiddenException(
                    "Only the item owner can mark a rental as completed"
            );
        }

        if (booking.getBookingStatus() != BookingStatus.RETURNED) {
            throw new BadRequestException(
                    "The returned item must be inspected before the booking can be completed"
            );
        }

        DepositTransaction deposit = depositRepository
                .findFirstByBookingBookingIdOrderByCreatedAtDesc(bookingId)
                .orElse(null);

        if (deposit != null
                && deposit.getDepositAmount() != null
                && deposit.getDepositAmount().compareTo(BigDecimal.ZERO) > 0) {
            boolean bothConfirmed = deposit.isOwnerConfirmed() && deposit.isBorrowerConfirmed();
            boolean settledState = deposit.getRefundStatus() == DepositRefundStatus.REFUNDED
                    || deposit.getRefundStatus() == DepositRefundStatus.PARTIAL_DEDUCTED
                    || deposit.getRefundStatus() == DepositRefundStatus.FORFEITED;
            if (!bothConfirmed || !settledState) {
                throw new BadRequestException(
                        "Both borrower and owner must confirm manual security deposit settlement before completing the rental"
                );
            }
        }

        booking.setBookingStatus(BookingStatus.COMPLETED);

        Booking saved = bookingRepository.save(booking);

        recordHistory(
                saved,
                BookingStatus.RETURNED,
                BookingStatus.COMPLETED,
                booking.getOwner(),
                "Rental completed after return inspection and manual deposit settlement confirmations."
        );

        notificationService.createNotification(
                booking.getBorrower(),
                "Rental Completed",
                "Your rental of \""
                        + booking.getProduct().getTitle()
                        + "\" is marked completed. Any pending manual deposit settlement is recorded separately.",
                NotificationType.BOOKING_COMPLETED,
                saved.getBookingId()
        );

        return dtoMapper.toBookingDto(saved, ownerId);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.PaymentTransactionDto> getMyPaymentTransactions() {

        Long userId = SecurityUtils.getCurrentUserId();

        return paymentRepository
        .findByPayerUserIdOrPayeeUserIdOrderByCreatedAtDesc(
                userId, userId, Pageable.unpaged()
        )
        .getContent()
        .stream()
        .map(dtoMapper::toPaymentDto)
        .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.DepositTransactionDto> getMyDepositTransactions() {

        Long userId = SecurityUtils.getCurrentUserId();

        return depositRepository
                .findByBorrowerUserIdOrOwnerUserIdOrderByCreatedAtDesc(
                        userId, userId
                )
                .stream()
                .map(dtoMapper::toDepositDto)
                .toList();
    }

    private void syncRequestStatus(
            Booking booking,
            BookingStatus status) {

        if (booking.getRequestId() != null) {
            bookingRequestRepository.findById(booking.getRequestId())
                    .ifPresent(req -> {
                        req.setRequestStatus(status);
                        bookingRequestRepository.save(req);
                    });
        }
    }

    private void recordHistory(
            Booking booking,
            BookingStatus from,
            BookingStatus to,
            User actor,
            String notes) {

        BookingStatusHistory history = new BookingStatusHistory();

        history.setBooking(booking);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setChangedBy(actor);
        history.setNotes(notes);

        statusHistoryRepository.save(history);
    }

    private ProductDtos.PagedResponse<BookingDtos.BookingDto> toPagedBookings(
            Page<Booking> results,
            Long currentUserId) {

        return new ProductDtos.PagedResponse<>(
                results.getContent()
                        .stream()
                        .map(b -> dtoMapper.toBookingDto(b, currentUserId))
                        .toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
