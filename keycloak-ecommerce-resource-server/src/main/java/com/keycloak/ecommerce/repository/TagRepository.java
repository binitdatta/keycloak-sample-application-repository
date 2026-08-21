package com.keycloak.ecommerce.repository;

import com.keycloak.ecommerce.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.Set;

public interface TagRepository extends JpaRepository<Tag, Long> {
    Optional<Tag> findBySlug(String slug);
    Set<Tag> findByIdIn(Set<Long> ids);
}
