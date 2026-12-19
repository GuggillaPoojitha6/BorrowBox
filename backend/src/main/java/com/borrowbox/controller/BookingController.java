
package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.BookingDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> createBooking(
            @Valid @RequestBody BookingDtos.CreateBookingRequest request) {

        BookingDtos.BookingDto created =
                bookingService.createBookingRequest(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Booking request sent to owner",
                        created
                ));
    }

    @GetMapping("/my-requests")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<BookingDtos.BookingDto>>> getMyRequests(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getMyRequests(status, page, size)
                )
        );
    }

    @GetMapping({"/owner/requests", "/owner-requests"})
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<BookingDtos.BookingDto>>> getOwnerRequests(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getOwnerRequests(status, page, size)
                )
        );
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<BookingDtos.BookingDto>>> getHistory(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getBookingHistory(
                                status, q, page, size
                        )
                )
        );
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<List<BookingDtos.PaymentTransactionDto>>> getMyPayments() {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getMyPaymentTransactions()
                )
        );
    }

    @GetMapping("/deposits")
    public ResponseEntity<ApiResponse<List<BookingDtos.DepositTransactionDto>>> getMyDeposits() {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getMyDepositTransactions()
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> getBookingById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        bookingService.getBookingById(id)
                )
        );
    }

    @PatchMapping({"/{id}/approve", "/{id}/accept"})
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> approveBooking(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Booking approved. Manual exchange is now pending.",
                        bookingService.approveBooking(id)
                )
        );
    }

    /**
     * Borrower reports that the manual exchange has taken place.
     * Owner acknowledgement is still required.
     */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> confirmBooking(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingDtos.ConfirmPaymentRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Manual exchange reported. Waiting for owner acknowledgement.",
                        bookingService.confirmBooking(id, request)
                )
        );
    }

    /**
     * Owner acknowledges receipt of the manual exchange.
     * This action allows the booking to become CONFIRMED.
     */
    @PostMapping("/{id}/confirm-receipt")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> acknowledgeManualExchange(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingDtos.AcknowledgeExchangeRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Manual exchange acknowledged by both parties. Pickup is now permitted.",
                        bookingService.acknowledgeManualExchange(id, request)
                )
        );
    }

    @PostMapping("/{id}/pickup")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> verifyPickup(
            @PathVariable Long id,
            @Valid @RequestBody BookingDtos.PickupConditionRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Pickup verified and rental is now active.",
                        bookingService.verifyPickup(id, request)
                )
        );
    }

    @PostMapping("/{id}/pickup/confirm")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> confirmPickup(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingDtos.ConfirmPickupRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Physical pickup handover confirmation recorded.",
                        bookingService.confirmPickup(id, request)
                )
        );
    }

    @PostMapping("/{id}/request-return")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> requestReturn(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingDtos.ReturnRequestDto request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Return request sent to owner.",
                        bookingService.requestReturn(id, request)
                )
        );
    }

    @PostMapping("/{id}/verify-return")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> verifyReturn(
            @PathVariable Long id,
            @Valid @RequestBody BookingDtos.VerifyReturnRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Return inspected. Manual deposit settlement is pending.",
                        bookingService.verifyReturn(id, request)
                )
        );
    }

    @PostMapping("/{id}/return/confirm")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> confirmReturnByBorrower(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Return inspection acknowledged by borrower.",
                        bookingService.confirmReturnByBorrower(id)
                )
        );
    }

    @PostMapping("/{id}/deposit/settle")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> settleDeposit(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingDtos.SettleDepositRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Manual security deposit settlement confirmation recorded.",
                        bookingService.settleDeposit(id, request)
                )
        );
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> rejectBooking(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Booking rejected.",
                        bookingService.rejectBooking(id)
                )
        );
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> cancelBooking(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Booking cancelled.",
                        bookingService.cancelBooking(id)
                )
        );
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> completeBooking(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Rental marked as completed. Deposit settlement remains separate.",
                        bookingService.completeBooking(id)
                )
        );
    }
}
