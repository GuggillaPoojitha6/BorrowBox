package com.borrowbox.repository;

import com.borrowbox.entity.BookingStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingStatusHistoryRepository extends JpaRepository<BookingStatusHistory, Long> {
    List<BookingStatusHistory> findByBookingBookingIdOrderByChangedAtAsc(Long bookingId);
}
