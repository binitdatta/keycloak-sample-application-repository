package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record ProductDto(
        Long id,
        Long categoryId,
        String categoryName,
        String sku,
        String name,
        String description,
        BigDecimal price,
        String currencyCode,
        Integer stockQuantity,
        Integer reorderLevel,
        String status,
        BigDecimal weightKg,
        List<ProductImageDto> images,
        Set<TagDto> tags,
        Integer version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
