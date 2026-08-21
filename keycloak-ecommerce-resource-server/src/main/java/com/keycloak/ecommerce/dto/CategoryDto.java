package com.keycloak.ecommerce.dto;

public record CategoryDto(
        Long id,
        Long parentId,
        String name,
        String slug,
        String description,
        boolean active
) {}
