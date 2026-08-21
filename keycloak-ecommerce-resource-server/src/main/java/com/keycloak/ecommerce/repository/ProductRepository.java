package com.keycloak.ecommerce.repository;

import com.keycloak.ecommerce.entity.Product;
import com.keycloak.ecommerce.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    @Query("""
           select p from Product p
           where (:name is null or lower(p.name) like lower(concat('%', :name, '%')))
             and (:categoryId is null or p.category.id = :categoryId)
             and (:status is null or p.status = :status)
           """)
    Page<Product> search(@Param("name") String name,
                          @Param("categoryId") Long categoryId,
                          @Param("status") ProductStatus status,
                          Pageable pageable);

    boolean existsBySku(String sku);
}
