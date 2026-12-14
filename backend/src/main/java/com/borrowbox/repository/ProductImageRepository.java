package com.borrowbox.repository;

import com.borrowbox.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findByProductProductIdOrderByIsPrimaryDescImageIdAsc(Long productId);
    long countByProductProductId(Long productId);
}
