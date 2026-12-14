package com.borrowbox.repository;

import com.borrowbox.entity.Product;
import com.borrowbox.enums.ApprovalStatus;
import com.borrowbox.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.productId = :id")
    Optional<Product> findByIdWithLock(@Param("id") Long id);

    Page<Product> findByOwnerUserIdAndStatusNot(Long ownerId, ProductStatus excludedStatus, Pageable pageable);

    Page<Product> findByOwnerUserIdAndStatus(Long ownerId, ProductStatus status, Pageable pageable);

    long countByOwnerUserIdAndStatus(Long ownerId, ProductStatus status);

    long countByOwnerUserIdAndStatusNot(Long ownerId, ProductStatus excludedStatus);

    long countByStatus(ProductStatus status);

    long countByStatusNot(ProductStatus excludedStatus);

    long countByApprovalStatusAndStatusNot(ApprovalStatus approvalStatus, ProductStatus excludedStatus);

    List<Product> findByStatusNotAndLatitudeIsNotNullAndLongitudeIsNotNull(ProductStatus excludedStatus);

    @Query("SELECT p.category.categoryName, COUNT(p) FROM Product p WHERE p.status <> com.borrowbox.enums.ProductStatus.REMOVED GROUP BY p.category.categoryName")
    List<Object[]> countProductsByCategory();
}
