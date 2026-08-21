package com.keycloak.ecommerce.dto;

import java.time.LocalDate;

public record CustomerProfileDto(
        LocalDate dateOfBirth,
        Integer loyaltyPoints,
        boolean marketingOptIn,
        String preferredLocale
) {}
