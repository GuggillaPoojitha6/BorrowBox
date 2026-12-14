package com.borrowbox.service;

import com.borrowbox.dto.CommonDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.*;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.DisputeStatus;
import com.borrowbox.enums.NotificationType;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.*;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class DisputeService {

    private final DisputeRepository disputeRepository;
    private final DisputeEvidenceRepository evidenceRepository;
    private final BookingRepository bookingRepository;
    private final DepositTransactionRepository depositRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public DisputeService(
            DisputeRepository disputeRepository,
            DisputeEvidenceRepository evidenceRepository,
            BookingRepository bookingRepository,
            DepositTransactionRepository depositRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            DtoMapper dtoMapper) {
        this.disputeRepository = disputeRepository;
        this.evidenceRepository = evidenceRepository;
        this.bookingRepository = bookingRepository;
        this.depositRepository = depositRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public CommonDtos.DisputeDto createDispute(CommonDtos.CreateDisputeRequest request, MultipartFile evidence) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isParticipant = booking.getOwner().getUserId().equals(userId)
                || booking.getBorrower().getUserId().equals(userId);
        if (!isParticipant) {
            throw new ForbiddenException("Only participants of the booking can raise a dispute");
        }

        Dispute dispute = new Dispute();
        dispute.setBooking(booking);
        dispute.setRaisedBy(user);
        dispute.setReason(request.getReason().trim());
        dispute.setDescription(request.getDescription().trim());
        dispute.setDisputeStatus(DisputeStatus.OPEN);

        String evidenceUrl = null;
        if (evidence != null && !evidence.isEmpty()) {
            evidenceUrl = fileStorageService.storeImage(evidence, "disputes");
            dispute.setEvidenceImage(evidenceUrl);
        }

        Dispute saved = disputeRepository.save(dispute);

        if (evidenceUrl != null) {
            DisputeEvidence ev = new DisputeEvidence();
            ev.setDispute(saved);
            ev.setUploadedBy(user);
            ev.setFileUrl(evidenceUrl);
            ev.setCaption("Initial evidence submitted with dispute");
            evidenceRepository.save(ev);
            saved.getEvidenceList().add(ev);
        }

        if (booking.getBookingStatus() == BookingStatus.ACTIVE
                || booking.getBookingStatus() == BookingStatus.RETURN_REQUESTED
                || booking.getBookingStatus() == BookingStatus.RETURNED) {
            booking.setBookingStatus(BookingStatus.DISPUTED);
            bookingRepository.save(booking);
        }

        User otherParty = booking.getOwner().getUserId().equals(userId) ? booking.getBorrower() : booking.getOwner();
        notificationService.createNotification(
                otherParty,
                "Dispute Raised",
                user.getFullName() + " raised a dispute for booking #" + booking.getBookingId()
                        + " (" + booking.getProduct().getTitle() + ").",
                NotificationType.DISPUTE_UPDATE,
                saved.getDisputeId()
        );

        return dtoMapper.toDisputeDto(saved);
    }

    @Transactional
    public CommonDtos.DisputeDto addEvidence(Long disputeId, MultipartFile file, String caption) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found"));

        boolean isParticipant = dispute.getBooking().getOwner().getUserId().equals(userId)
                || dispute.getBooking().getBorrower().getUserId().equals(userId)
                || SecurityUtils.isAdmin();
        if (!isParticipant) {
            throw new ForbiddenException("Only booking participants can upload dispute evidence");
        }

        String url = fileStorageService.storeImage(file, "disputes");
        DisputeEvidence ev = new DisputeEvidence();
        ev.setDispute(dispute);
        ev.setUploadedBy(user);
        ev.setFileUrl(url);
        ev.setCaption(caption != null && !caption.isBlank() ? caption.trim() : "Supporting evidence");
        evidenceRepository.save(ev);
        dispute.getEvidenceList().add(ev);
        if (dispute.getEvidenceImage() == null) {
            dispute.setEvidenceImage(url);
            disputeRepository.save(dispute);
        }
        return dtoMapper.toDisputeDto(dispute);
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.DisputeDto> getMyDisputes() {
        Long userId = SecurityUtils.getCurrentUserId();
        return disputeRepository.findAllInvolvingUser(userId).stream()
                .map(dtoMapper::toDisputeDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<CommonDtos.DisputeDto> getAllDisputesForAdmin(DisputeStatus status, int page, int size) {
        Page<Dispute> results = disputeRepository.findAllByStatus(
                status, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                results.getContent().stream().map(dtoMapper::toDisputeDto).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.hasNext()
        );
    }

    @Transactional
    public CommonDtos.DisputeDto updateDisputeByAdmin(Long disputeId, CommonDtos.UpdateDisputeRequest request) {
        Long adminId = SecurityUtils.getCurrentUserId();
        User admin = userRepository.findById(adminId).orElse(null);
        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found"));

        dispute.setDisputeStatus(request.getDisputeStatus());
        dispute.setAdminRemarks(request.getAdminRemarks() != null ? request.getAdminRemarks().trim() : null);
        dispute.setResolutionNotes(request.getResolutionNotes() != null ? request.getResolutionNotes().trim() : null);
        if (request.getRefundAdjustment() != null) {
            dispute.setRefundAdjustment(request.getRefundAdjustment());
        }

        if (request.getDisputeStatus() == DisputeStatus.RESOLVED || request.getDisputeStatus() == DisputeStatus.DISMISSED) {
            dispute.setResolvedAt(Instant.now());
            dispute.setResolvedBy(admin);

            Booking booking = dispute.getBooking();
            if (booking.getBookingStatus() == BookingStatus.DISPUTED) {
                booking.setBookingStatus(BookingStatus.COMPLETED);
                bookingRepository.save(booking);
            }
            if (request.getRefundAdjustment() != null) {
                depositRepository.findFirstByBookingBookingIdOrderByCreatedAtDesc(booking.getBookingId())
                        .ifPresent(dt -> {
                            BigDecimal totalDep = dt.getDepositAmount();
                            BigDecimal refunded = request.getRefundAdjustment().min(totalDep).max(BigDecimal.ZERO);
                            BigDecimal deducted = totalDep.subtract(refunded).max(BigDecimal.ZERO);
                            dt.setRefundedAmount(refunded);
                            dt.setDeductedAmount(deducted);
                            dt.setRefundStatus(deducted.compareTo(BigDecimal.ZERO) > 0
                                    ? DepositRefundStatus.PARTIAL_DEDUCTED
                                    : DepositRefundStatus.REFUNDED);
                            dt.setReason("Dispute resolution adjustment by Admin");
                            dt.setProcessedAt(Instant.now());
                            depositRepository.save(dt);
                        });
            }
        } else {
            dispute.setResolvedAt(null);
        }

        Dispute saved = disputeRepository.save(dispute);
        auditLogService.record("DISPUTE_UPDATED", "DISPUTE", disputeId,
                "Updated dispute #" + disputeId + " to " + saved.getDisputeStatus());

        notificationService.createNotification(
                dispute.getRaisedBy(),
                "Dispute Status Updated",
                "Your dispute #" + dispute.getDisputeId() + " is now " + dispute.getDisputeStatus() + ".",
                NotificationType.DISPUTE_UPDATE,
                saved.getDisputeId()
        );

        return dtoMapper.toDisputeDto(saved);
    }
}
