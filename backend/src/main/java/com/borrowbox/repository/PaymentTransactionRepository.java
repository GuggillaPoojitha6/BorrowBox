package com.borrowbox.repository;

import com.borrowbox.entity.PaymentTransaction;
import com.borrowbox.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findFirstByBookingBookingIdOrderByCreatedAtDesc(Long bookingId);
    List<PaymentTransaction> findByPayerUserIdOrPayeeUserIdOrderByCreatedAtDesc(Long payerId, Long payeeId);
    Page<PaymentTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.rentalAmount), 0) FROM PaymentTransaction p WHERE p.paymentStatus = :status")
    BigDecimal sumRentalAmountByStatus(@Param("status") PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.platformFee), 0) FROM PaymentTransaction p WHERE p.paymentStatus = :status")
    BigDecimal sumPlatformFeeByStatus(@Param("status") PaymentStatus status);
}
