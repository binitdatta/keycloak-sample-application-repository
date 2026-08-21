package com.keycloak.ecommerce.repository;

import com.keycloak.ecommerce.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByKeycloakSubject(String keycloakSubject);
    Optional<Customer> findByEmail(String email);
    boolean existsByEmail(String email);
}
