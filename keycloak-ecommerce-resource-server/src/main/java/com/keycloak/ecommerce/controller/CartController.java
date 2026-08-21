package com.keycloak.ecommerce.controller;

import com.keycloak.ecommerce.dto.AddCartItemRequest;
import com.keycloak.ecommerce.dto.CartDto;
import com.keycloak.ecommerce.dto.CustomerDto;
import com.keycloak.ecommerce.dto.UpdateCartItemRequest;
import com.keycloak.ecommerce.service.CartService;
import com.keycloak.ecommerce.service.CustomerService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * Cart is always resolved for the currently authenticated customer (JWT "sub").
 * There is no /carts/{id} — a shopper only ever has one active cart, and only
 * ever operates on their own (see Cart's One-to-One with Customer).
 */
@RestController
@RequestMapping("/api/v1/carts/me")
@RequiredArgsConstructor
@Tag(name = "Carts")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;
    private final CustomerService customerService;

    @GetMapping
    public CartDto myCart(@AuthenticationPrincipal Jwt jwt) {
        return cartService.findByCustomerId(customerId(jwt));
    }

    @PostMapping("/items")
    public CartDto addItem(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(customerId(jwt), request);
    }

    @PutMapping("/items/{cartItemId}")
    public CartDto updateItem(@AuthenticationPrincipal Jwt jwt, @PathVariable Long cartItemId,
                               @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateItemQuantity(customerId(jwt), cartItemId, request);
    }

    @DeleteMapping("/items/{cartItemId}")
    public CartDto removeItem(@AuthenticationPrincipal Jwt jwt, @PathVariable Long cartItemId) {
        return cartService.removeItem(customerId(jwt), cartItemId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@AuthenticationPrincipal Jwt jwt) {
        cartService.clear(customerId(jwt));
    }

    private Long customerId(Jwt jwt) {
        CustomerDto customer = customerService.findBySubject(jwt.getSubject());
        return customer.id();
    }
}
