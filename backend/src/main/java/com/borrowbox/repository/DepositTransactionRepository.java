package com.borrowbox.repository;

import com.borrowbox.entity.DepositTransaction;
import com.borrowbox.enums.DepositRefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DepositTransactionRepository extends JpaRepository<DepositTransaction, Long> {
    Optional<DepositTransaction> findFirstByBookingBookingIdOrderByCreatedAtDesc(Long bookingId);
    List<DepositTransaction> findByBorrowerUserIdOrOwnerUserIdOrderByCreatedAtDesc(Long borrowerId, Long ownerId);
    Page<DepositTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT COALESCE(SUM(d.depositAmount), 0) FROM DepositTransaction d WHERE d.refundStatus = :status")
    BigDecimal sumDepositByStatus(@Param("status") DepositRefundStatus status);

    @Query("SELECT COALESCE(SUM(d.refundedAmount), 0) FROM DepositTransaction d")
    BigDecimal sumTotalRefunded();
}
