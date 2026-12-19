
package com.borrowbox.repository;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.borrowbox.entity.PaymentTransaction;
import com.borrowbox.enums.PaymentStatus;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findFirstByBookingBookingIdOrderByCreatedAtDesc(
            Long bookingId
    );

    long countByPayeeUserIdAndPaymentStatus(Long payeeId, PaymentStatus status);

    Page<PaymentTransaction> findByPayerUserIdOrPayeeUserIdOrderByCreatedAtDesc(
            Long payerId,
            Long payeeId,
            Pageable pageable
    );

    Page<PaymentTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
        SELECT COALESCE(SUM(p.rentalAmount), 0)
        FROM PaymentTransaction p
        WHERE p.paymentStatus = :status
    """)
    BigDecimal sumRentalAmountByStatus(@Param("status") PaymentStatus status);

    @Query("""
        SELECT COALESCE(SUM(p.platformFee), 0)
        FROM PaymentTransaction p
        WHERE p.paymentStatus = :status
    """)
    BigDecimal sumPlatformFeeByStatus(@Param("status") PaymentStatus status);
}
