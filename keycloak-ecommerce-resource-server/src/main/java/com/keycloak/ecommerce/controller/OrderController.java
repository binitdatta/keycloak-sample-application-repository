package com.keycloak.ecommerce.controller;

import com.keycloak.ecommerce.dto.CustomerDto;
import com.keycloak.ecommerce.dto.OrderDto;
import com.keycloak.ecommerce.service.CustomerService;
import com.keycloak.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;
    private final CustomerService customerService;

    @GetMapping("/me")
    @Operation(summary = "List the current caller's own order history")
    public Page<OrderDto> myOrders(@AuthenticationPrincipal Jwt jwt, @PageableDefault(size = 20, sort = "placedAt") Pageable pageable) {
        CustomerDto customer = customerService.findBySubject(jwt.getSubject());
        return orderService.findByCustomer(customer.id(), pageable);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List/filter all orders (ADMIN only)")
    public Page<OrderDto> findAll(@RequestParam(required = false) String status,
                                   @PageableDefault(size = 20, sort = "placedAt") Pageable pageable) {
        return orderService.findAll(status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @GetMapping("/number/{orderNumber}")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto findByOrderNumber(@PathVariable String orderNumber) {
        return orderService.findByOrderNumber(orderNumber);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Transition order status through its state machine (ADMIN only)")
    public OrderDto transitionStatus(@PathVariable Long id, @RequestParam String status) {
        return orderService.transitionStatus(id, status);
    }
}
