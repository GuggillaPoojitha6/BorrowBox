package com.borrowbox.repository;

import com.borrowbox.entity.PickupConditionReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PickupConditionReportRepository extends JpaRepository<PickupConditionReport, Long> {
    Optional<PickupConditionReport> findByBookingBookingId(Long bookingId);
}
