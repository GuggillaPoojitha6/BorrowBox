package com.borrowbox.repository;

import com.borrowbox.entity.Booking;
import com.borrowbox.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        SELECT b FROM Booking b
        WHERE b.product.productId = :productId
          AND b.bookingStatus IN (
              com.borrowbox.enums.BookingStatus.APPROVED,
              com.borrowbox.enums.BookingStatus.CONFIRMED,
              com.borrowbox.enums.BookingStatus.ACTIVE,
              com.borrowbox.enums.BookingStatus.RETURN_REQUESTED
          )
          AND b.startDate < :endDate
          AND b.endDate > :startDate
    """)
    List<Booking> findOverlappingReservedBookings(
            @Param("productId") Long productId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.product.productId = :productId
          AND b.bookingStatus IN (
              com.borrowbox.enums.BookingStatus.APPROVED,
              com.borrowbox.enums.BookingStatus.CONFIRMED,
              com.borrowbox.enums.BookingStatus.ACTIVE,
              com.borrowbox.enums.BookingStatus.RETURN_REQUESTED
          )
          AND b.endDate >= :fromDate
        ORDER BY b.startDate ASC
    """)
    List<Booking> findUpcomingReservedBookings(@Param("productId") Long productId, @Param("fromDate") LocalDate fromDate);

    @Query("""
        SELECT COUNT(b) > 0 FROM Booking b
        WHERE b.product.productId = :productId
          AND b.borrower.userId = :borrowerId
          AND b.bookingStatus IN (
              com.borrowbox.enums.BookingStatus.APPROVED,
              com.borrowbox.enums.BookingStatus.CONFIRMED,
              com.borrowbox.enums.BookingStatus.ACTIVE,
              com.borrowbox.enums.BookingStatus.RETURN_REQUESTED,
              com.borrowbox.enums.BookingStatus.RETURNED,
              com.borrowbox.enums.BookingStatus.COMPLETED
          )
    """)
    boolean hasApprovedOrActiveBookingForItem(@Param("productId") Long productId, @Param("borrowerId") Long borrowerId);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.borrower.userId = :borrowerId
          AND (:status IS NULL OR b.bookingStatus = :status)
        ORDER BY b.requestedAt DESC
    """)
    Page<Booking> findByBorrower(@Param("borrowerId") Long borrowerId, @Param("status") BookingStatus status, Pageable pageable);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.owner.userId = :ownerId
          AND (:status IS NULL OR b.bookingStatus = :status)
        ORDER BY b.requestedAt DESC
    """)
    Page<Booking> findByOwner(@Param("ownerId") Long ownerId, @Param("status") BookingStatus status, Pageable pageable);

    @Query("""
        SELECT b FROM Booking b
        WHERE (b.borrower.userId = :userId OR b.owner.userId = :userId)
          AND (:status IS NULL OR b.bookingStatus = :status)
          AND (:q IS NULL OR :q = ''
              OR LOWER(b.product.title) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(b.owner.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(b.borrower.fullName) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY b.requestedAt DESC
    """)
    Page<Booking> findHistoryForUser(
            @Param("userId") Long userId,
            @Param("status") BookingStatus status,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
        SELECT b FROM Booking b
        WHERE (:status IS NULL OR b.bookingStatus = :status)
          AND (:q IS NULL OR :q = ''
              OR LOWER(b.product.title) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(b.owner.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(b.borrower.fullName) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY b.requestedAt DESC
    """)
    Page<Booking> findAllForAdmin(@Param("status") BookingStatus status, @Param("q") String q, Pageable pageable);

    long countByOwnerUserIdAndBookingStatus(Long ownerId, BookingStatus status);

    long countByOwnerUserIdAndBookingStatusIn(Long ownerId, List<BookingStatus> statuses);

    long countByBookingStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.rentalAmount), 0) FROM Booking b WHERE b.owner.userId = :ownerId AND b.bookingStatus IN (com.borrowbox.enums.BookingStatus.CONFIRMED, com.borrowbox.enums.BookingStatus.ACTIVE, com.borrowbox.enums.BookingStatus.RETURN_REQUESTED, com.borrowbox.enums.BookingStatus.RETURNED, com.borrowbox.enums.BookingStatus.COMPLETED)")
    BigDecimal sumOwnerEarnings(@Param("ownerId") Long ownerId);
}
