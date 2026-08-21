package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;

public record CartItemDto(
        Long id,
        Long productId,
        String productName,
        String productSku,
        Integer quantity,
        BigDecimal unitPriceSnapshot,
        BigDecimal lineTotal
) {}
