
package com.borrowbox.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.borrowbox.entity.Location;

public interface LocationRepository extends JpaRepository<Location, Long> {

    List<Location> findByActiveTrueOrderByCityAscAreaAsc();

    List<Location> findByCityIgnoreCaseAndActiveTrueOrderByAreaAsc(String city);

    Optional<Location> findFirstByCityIgnoreCaseAndAreaIgnoreCaseAndActiveTrue(
            String city,
            String area
    );
}
