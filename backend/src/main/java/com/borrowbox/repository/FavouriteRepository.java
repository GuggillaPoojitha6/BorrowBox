package com.borrowbox.repository;

import com.borrowbox.entity.Favourite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {
    List<Favourite> findByUserUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Favourite> findByUserUserIdAndProductProductId(Long userId, Long productId);
    boolean existsByUserUserIdAndProductProductId(Long userId, Long productId);
    void deleteByUserUserIdAndProductProductId(Long userId, Long productId);
}
