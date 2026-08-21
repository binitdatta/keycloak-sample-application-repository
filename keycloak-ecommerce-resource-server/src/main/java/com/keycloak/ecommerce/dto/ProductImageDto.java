package com.keycloak.ecommerce.dto;

public record ProductImageDto(
        Long id,
        String url,
        String altText,
        Integer sortOrder,
        boolean primary
) {}
