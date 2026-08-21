package com.keycloak.ecommerce.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;

public record ProductUpdateRequest(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 8000) String description,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal price,
        @NotBlank @Size(min = 3, max = 3) String currencyCode,
        @NotNull @Min(0) Integer stockQuantity,
        @Min(0) Integer reorderLevel,
        @NotBlank String status,
        BigDecimal weightKg,
        Set<Long> tagIds,
        @NotNull Integer version
) {}
