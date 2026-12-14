package com.borrowbox.repository;

import com.borrowbox.entity.Dispute;
import com.borrowbox.enums.DisputeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {
    List<Dispute> findByRaisedByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("""
        SELECT d FROM Dispute d
        WHERE d.raisedBy.userId = :userId
           OR d.booking.owner.userId = :userId
           OR d.booking.borrower.userId = :userId
        ORDER BY d.createdAt DESC
    """)
    List<Dispute> findAllInvolvingUser(@Param("userId") Long userId);

    @Query("""
        SELECT d FROM Dispute d
        WHERE (:status IS NULL OR d.disputeStatus = :status)
        ORDER BY d.createdAt DESC
    """)
    Page<Dispute> findAllByStatus(@Param("status") DisputeStatus status, Pageable pageable);

    long countByDisputeStatusIn(List<DisputeStatus> statuses);
}
