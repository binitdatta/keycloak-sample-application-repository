package com.keycloak.ecommerce.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CustomerDto(
        Long id,
        String keycloakSubject,
        String email,
        String firstName,
        String lastName,
        String phone,
        String status,
        CustomerProfileDto profile,
        List<AddressDto> addresses,
        LocalDateTime createdAt
) {}
