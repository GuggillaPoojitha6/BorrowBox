package com.borrowbox.repository;

import com.borrowbox.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByReviewedUserUserIdOrderByCreatedAtDesc(Long reviewedUserId);
    List<Review> findByItemProductIdOrderByCreatedAtDesc(Long itemId);
    boolean existsByBookingBookingIdAndReviewerUserId(Long bookingId, Long reviewerId);
    List<Review> findByBookingBookingId(Long bookingId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.reviewedUser.userId = :userId")
    Double findAverageRatingForUser(@Param("userId") Long userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.item.productId = :itemId")
    Double findAverageRatingForItem(@Param("itemId") Long itemId);

    long countByReviewedUserUserId(Long userId);
    long countByItemProductId(Long itemId);
    org.springframework.data.domain.Page<Review> findAllByOrderByCreatedAtDesc(org.springframework.data.domain.Pageable pageable);
}
