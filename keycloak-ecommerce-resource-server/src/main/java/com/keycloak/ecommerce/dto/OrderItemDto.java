package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;

public record OrderItemDto(
        Long id,
        Long productId,
        String productNameSnapshot,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}
