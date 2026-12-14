package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.enums.PricingPeriod;
import com.borrowbox.enums.ProductCondition;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.service.AvailabilityService;
import com.borrowbox.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping({"/api/products", "/api/items"})
public class ProductController {

    private final ProductService productService;
    private final AvailabilityService availabilityService;

    public ProductController(ProductService productService, AvailabilityService availabilityService) {
        this.productService = productService;
        this.availabilityService = availabilityService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> createProduct(
            @Valid @RequestBody ProductDtos.ProductRequest request) {
        ProductDtos.ProductDto created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Item listing created", created));
    }

    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> uploadImages(
            @PathVariable Long id,
            @RequestParam("images") List<MultipartFile> images) {
        return ResponseEntity.ok(ApiResponse.ok("Images uploaded", productService.uploadImages(id, images)));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> deleteImage(
            @PathVariable Long id,
            @PathVariable Long imageId) {
        return ResponseEntity.ok(ApiResponse.ok("Image removed", productService.deleteImage(id, imageId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<ProductDtos.ProductDto>>> searchProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) ProductCondition condition,
            @RequestParam(required = false) PricingPeriod pricingPeriod,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(ApiResponse.ok(productService.searchProducts(
                q, city, categoryId, minPrice, maxPrice, condition, pricingPeriod, minRating, startDate, endDate, sort, page, size)));
    }

    @GetMapping("/owner/my-listings")
    public ResponseEntity<ApiResponse<ProductDtos.PagedResponse<ProductDtos.ProductDto>>> getOwnerListings(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getOwnerListings(status, page, size)));
    }

    @GetMapping("/owner/dashboard")
    public ResponseEntity<ApiResponse<ProductDtos.OwnerDashboardDto>> getOwnerDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getOwnerDashboard()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getProductById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Item updated", productService.updateProduct(id, request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ProductDtos.ProductDto>> updateProductStatus(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.ProductStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Listing status updated", productService.updateProductStatus(id, request.getStatus())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Item deleted", null));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<ProductDtos.AvailabilityOverviewDto>> getAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(availabilityService.getAvailabilityOverview(id)));
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<ProductDtos.AvailabilityOverviewDto>> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.AvailabilityUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Availability updated", availabilityService.updateAvailability(id, request)));
    }

    @GetMapping("/{id}/availability/check")
    public ResponseEntity<ApiResponse<ProductDtos.AvailabilityCheckResponse>> checkAvailability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.ok(availabilityService.checkAvailability(id, startDate, endDate)));
    }
}
