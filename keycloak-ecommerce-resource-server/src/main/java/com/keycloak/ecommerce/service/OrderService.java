package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.OrderDto;
import com.keycloak.ecommerce.entity.Order;
import com.keycloak.ecommerce.entity.OrderStatus;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private static final Set<OrderStatus> TERMINAL = Set.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REFUNDED);

    // Simple, explicit state machine — avoids illegal transitions like DELIVERED -> PENDING.
    private static final java.util.Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = java.util.Map.of(
            OrderStatus.PENDING,    Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED,  Set.of(OrderStatus.PAID, OrderStatus.CANCELLED),
            OrderStatus.PAID,       Set.of(OrderStatus.FULFILLING, OrderStatus.REFUNDED),
            OrderStatus.FULFILLING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED,    Set.of(OrderStatus.DELIVERED, OrderStatus.REFUNDED),
            OrderStatus.DELIVERED,  Set.of(),
            OrderStatus.CANCELLED,  Set.of(),
            OrderStatus.REFUNDED,   Set.of()
    );

    private final OrderRepository orderRepository;
    private final EntityMapper mapper;

    public Page<OrderDto> findByCustomer(Long customerId, Pageable pageable) {
        return orderRepository.findByCustomerId(customerId, pageable).map(mapper::toDto);
    }

    public Page<OrderDto> findAll(String status, Pageable pageable) {
        if (status == null) return orderRepository.findAll(pageable).map(mapper::toDto);
        return orderRepository.findByStatus(OrderStatus.valueOf(status.toUpperCase()), pageable).map(mapper::toDto);
    }

    public OrderDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    public OrderDto findByOrderNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        return mapper.toDto(order);
    }

    @Transactional
    public OrderDto transitionStatus(Long id, String newStatusRaw) {
        Order order = getOrThrow(id);
        OrderStatus current = order.getStatus();
        OrderStatus target = OrderStatus.valueOf(newStatusRaw.toUpperCase());

        if (TERMINAL.contains(current)) {
            throw new BusinessRuleViolationException("Order " + order.getOrderNumber() + " is already " + current + " (terminal state)");
        }
        if (!ALLOWED_TRANSITIONS.get(current).contains(target)) {
            throw new BusinessRuleViolationException(
                    "Illegal order status transition: " + current + " -> " + target);
        }
        order.setStatus(target);
        return mapper.toDto(order);
    }

    private Order getOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
    }
}
