package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/reviews")
    public ResponseEntity<ApiResponse<CommonDtos.ReviewDto>> createReview(
            @Valid @RequestBody CommonDtos.CreateReviewRequest request) {
        CommonDtos.ReviewDto created = reviewService.createReview(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Review submitted successfully", created));
    }

    @GetMapping("/users/{id}/reviews")
    public ResponseEntity<ApiResponse<CommonDtos.UserReviewsResponse>> getUserReviews(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getUserReviews(id)));
    }

    @GetMapping({"/items/{id}/reviews", "/products/{id}/reviews"})
    public ResponseEntity<ApiResponse<List<CommonDtos.ReviewDto>>> getItemReviews(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getItemReviews(id)));
    }
}
