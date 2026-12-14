package com.borrowbox.repository;

import com.borrowbox.entity.ReturnConditionReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ReturnConditionReportRepository extends JpaRepository<ReturnConditionReport, Long> {
    Optional<ReturnConditionReport> findByBookingBookingId(Long bookingId);
}
