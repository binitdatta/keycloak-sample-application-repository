package com.keycloak.ecommerce.repository;

import com.keycloak.ecommerce.entity.Checkout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CheckoutRepository extends JpaRepository<Checkout, Long> {
    Optional<Checkout> findByCartId(Long cartId);
    Optional<Checkout> findByIdempotencyKey(String idempotencyKey);
}
