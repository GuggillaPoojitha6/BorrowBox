package com.borrowbox.repository;

import com.borrowbox.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByProductProductIdOrderByStartDateAsc(Long productId);
    void deleteByProductProductId(Long productId);
}
