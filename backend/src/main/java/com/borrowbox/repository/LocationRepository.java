package com.borrowbox.repository;

import com.borrowbox.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LocationRepository extends JpaRepository<Location, Long> {
    List<Location> findByActiveTrueOrderByCityAscAreaAsc();
    List<Location> findByCityIgnoreCaseAndActiveTrueOrderByAreaAsc(String city);
    Optional<Location> findFirstByCityIgnoreCaseAndAreaIgnoreCase(String city, String area);
}
