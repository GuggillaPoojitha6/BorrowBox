package com.borrowbox.service;

import com.borrowbox.dto.CommonDtos;
import com.borrowbox.entity.Booking;
import com.borrowbox.entity.Review;
import com.borrowbox.entity.User;
import com.borrowbox.enums.BookingStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ConflictException;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.BookingRepository;
import com.borrowbox.repository.ReviewRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            DtoMapper dtoMapper) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public CommonDtos.ReviewDto createReview(CommonDtos.CreateReviewRequest request) {
        Long reviewerId = SecurityUtils.getCurrentUserId();
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getBookingStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("Reviews can only be submitted after a rental is completed");
        }

        boolean isOwner = booking.getOwner().getUserId().equals(reviewerId);
        boolean isBorrower = booking.getBorrower().getUserId().equals(reviewerId);
        if (!isOwner && !isBorrower) {
            throw new ForbiddenException("You are not a participant in this booking");
        }

        if (reviewRepository.existsByBookingBookingIdAndReviewerUserId(booking.getBookingId(), reviewerId)) {
            throw new ConflictException("You have already submitted a review for this booking");
        }

        User reviewer = isOwner ? booking.getOwner() : booking.getBorrower();
        User reviewedUser = isOwner ? booking.getBorrower() : booking.getOwner();

        Review review = new Review();
        review.setBooking(booking);
        review.setItem(booking.getProduct());
        review.setReviewer(reviewer);
        review.setReviewedUser(reviewedUser);
        review.setRating(request.getRating());
        review.setComment(request.getComment() != null ? request.getComment().trim() : null);

        return dtoMapper.toReviewDto(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public CommonDtos.UserReviewsResponse getUserReviews(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<CommonDtos.ReviewDto> reviews = reviewRepository.findByReviewedUserUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(dtoMapper::toReviewDto)
                .toList();
        Double avg = reviewRepository.findAverageRatingForUser(userId);

        CommonDtos.UserReviewsResponse response = new CommonDtos.UserReviewsResponse();
        response.setUser(dtoMapper.toPublicUser(user, false));
        response.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
        response.setTotalReviews((long) reviews.size());
        response.setReviews(reviews);
        return response;
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.ReviewDto> getItemReviews(Long itemId) {
        return reviewRepository.findByItemProductIdOrderByCreatedAtDesc(itemId)
                .stream()
                .map(dtoMapper::toReviewDto)
                .toList();
    }
}
