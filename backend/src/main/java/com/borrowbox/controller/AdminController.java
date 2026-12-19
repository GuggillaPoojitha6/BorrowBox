package com.borrowbox.controller;

import com.borrowbox.dto.*;
import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.enums.DisputeStatus;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.service.AdminService;
import com.borrowbox.service.CategoryService;
import com.borrowbox.service.DisputeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final DisputeService disputeService;
    private final CategoryService categoryService;

    public AdminController(
            AdminService adminService,
            DisputeService disputeService,
            CategoryService categoryService) {
        this.adminService = adminService;
        this.disputeService = disputeService;
        this.categoryService = categoryService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<CommonDtos.AdminDashboardDto>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboardStats()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<AuthDtos.UserSummaryDto>>> getUsers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getUsers(q, status, page, size)));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AuthDtos.UserSummaryDto>> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody CommonDtos.UpdateUserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated", adminService.updateUserStatus(id, request.getAccountStatus())));
    }

    @GetMapping({"/products", "/items"})
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<ProductDtos.ProductDto>>> getProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getProducts(q, status, categoryId, page, size)));
    }

    @PatchMapping({"/products/{id}/approval", "/items/{id}/approval"})
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> updateItemApproval(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.ApprovalStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Item moderation status updated",
                adminService.updateItemApproval(id, request.getApprovalStatus())));
    }

    @DeleteMapping({"/products/{id}", "/items/{id}"})
    public ResponseEntity<ApiResponse<Void>> removeProduct(@PathVariable Long id) {
        adminService.removeProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Item removed by admin", null));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CategoryDtos.CategoryDto>> createCategory(
            @Valid @RequestBody CategoryDtos.CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Category created", categoryService.createCategory(request)));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<CategoryDtos.CategoryDto>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDtos.CategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated", categoryService.updateCategory(id, request)));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.ok("Category deleted", null));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<BookingDtos.BookingDto>>> getBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBookings(status, q, page, size)));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingDtos.BookingDto>> getBookingDetails(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBookingDetails(id)));
    }

    @GetMapping("/disputes")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<CommonDtos.DisputeDto>>> getDisputes(
            @RequestParam(required = false) DisputeStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok(disputeService.getAllDisputesForAdmin(status, page, size)));
    }

    @PatchMapping("/disputes/{id}")
    public ResponseEntity<ApiResponse<CommonDtos.DisputeDto>> updateDispute(
            @PathVariable Long id,
            @Valid @RequestBody CommonDtos.UpdateDisputeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Dispute updated", disputeService.updateDisputeByAdmin(id, request)));
    }

    @GetMapping("/finance")
    public ResponseEntity<ApiResponse<CommonDtos.AdminFinanceOverviewDto>> getFinanceOverview() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getFinanceOverview()));
    }

    @GetMapping("/communications")
    public ResponseEntity<ApiResponse<List<CommonDtos.ConversationDto>>> getCommunications() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCommunicationOverview()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<CommonDtos.NotificationDto>>> getNotifications() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getNotificationsOverview()));
    }

    @GetMapping("/locations/items")
    public ResponseEntity<ApiResponse<List<ProductDtos.ProductDto>>> getMapItems() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getMapItemsOverview()));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<CommonDtos.AuditLogDto>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAuditLogs(page, size)));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<CommonDtos.AdminReportsDto>> getReports() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getReports()));
    }

    @GetMapping("/reviews")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<CommonDtos.ReviewDto>>> getReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getReviews(page, size)));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable Long id) {
        adminService.deleteReview(id);
        return ResponseEntity.ok(ApiResponse.ok("Review removed by admin", null));
    }
}
