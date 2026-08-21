package com.keycloak.ecommerce.controller;

import com.keycloak.ecommerce.dto.CheckoutDto;
import com.keycloak.ecommerce.dto.CheckoutRequest;
import com.keycloak.ecommerce.dto.CustomerDto;
import com.keycloak.ecommerce.service.CheckoutService;
import com.keycloak.ecommerce.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/checkouts")
@RequiredArgsConstructor
@Tag(name = "Checkouts")
@SecurityRequirement(name = "bearerAuth")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final CustomerService customerService;

    @PostMapping("/me")
    @Operation(summary = "Convert the caller's active cart into an order. Idempotent by Idempotency-Key.")
    public CheckoutDto checkout(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CheckoutRequest request) {
        CustomerDto customer = customerService.findBySubject(jwt.getSubject());
        return checkoutService.checkout(customer.id(), request);
    }
}
