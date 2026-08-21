package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.CheckoutDto;
import com.keycloak.ecommerce.dto.CheckoutRequest;
import com.keycloak.ecommerce.entity.*;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Orchestrates the Cart -> Order -> Payment pipeline behind a single ACID
 * transaction: validates addresses, reserves stock per line item, snapshots
 * pricing onto the order, opens a payment record, and marks the cart
 * CHECKED_OUT. Idempotency-Key prevents duplicate order creation on client retry.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CheckoutService {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.08");     // flat 8% demo rate
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("100.00");
    private static final BigDecimal FLAT_SHIPPING_FEE = new BigDecimal("9.99");

    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final CheckoutRepository checkoutRepository;
    private final PaymentRepository paymentRepository;
    private final ProductService productService;
    private final EntityMapper mapper;

    public CheckoutDto checkout(Long customerId, CheckoutRequest req) {
        // Idempotency: replaying the same key returns the original result instead of double-charging.
        var existing = checkoutRepository.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            return mapper.toDto(existing.get());
        }

        Cart cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("No cart found for customer id: " + customerId));

        if (cart.getStatus() != CartStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Cart is " + cart.getStatus() + " and cannot be checked out again");
        }
        if (cart.getItems().isEmpty()) {
            throw new BusinessRuleViolationException("Cannot checkout an empty cart");
        }

        Address billing = addressRepository.findById(req.billingAddressId())
                .orElseThrow(() -> ResourceNotFoundException.of("Address", req.billingAddressId()));
        Address shipping = addressRepository.findById(req.shippingAddressId())
                .orElseThrow(() -> ResourceNotFoundException.of("Address", req.shippingAddressId()));

        if (!billing.getCustomer().getId().equals(customerId) || !shipping.getCustomer().getId().equals(customerId)) {
            throw new BusinessRuleViolationException("Address does not belong to this customer");
        }

        // 1. Reserve stock and snapshot pricing for every line item BEFORE creating the order,
        //    so an out-of-stock item aborts the whole transaction (all-or-nothing).
        BigDecimal subtotal = BigDecimal.ZERO;
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .customer(cart.getCustomer())
                .billingAddress(billing)
                .shippingAddress(shipping)
                .status(OrderStatus.PENDING)
                .currencyCode(cart.getCurrencyCode())
                .subtotal(BigDecimal.ZERO)     // filled in below
                .taxAmount(BigDecimal.ZERO)
                .shippingAmount(BigDecimal.ZERO)
                .totalAmount(BigDecimal.ZERO)
                .build();

        for (CartItem ci : cart.getItems()) {
            productService.reserveStock(ci.getProduct().getId(), ci.getQuantity());

            BigDecimal lineTotal = ci.getUnitPriceSnapshot().multiply(BigDecimal.valueOf(ci.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            OrderItem orderItem = OrderItem.builder()
                    .product(ci.getProduct())
                    .productNameSnapshot(ci.getProduct().getName())
                    .quantity(ci.getQuantity())
                    .unitPrice(ci.getUnitPriceSnapshot())
                    .lineTotal(lineTotal)
                    .build();
            order.addItem(orderItem);
        }

        BigDecimal tax = subtotal.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal shippingFee = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? BigDecimal.ZERO : FLAT_SHIPPING_FEE;
        BigDecimal total = subtotal.add(tax).add(shippingFee);

        order.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        order.setTaxAmount(tax);
        order.setShippingAmount(shippingFee);
        order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        order.setStatus(OrderStatus.CONFIRMED);

        Order savedOrder = orderRepository.save(order);

        // 2. Open a payment record (PENDING -> a real gateway integration would
        //    call out here and update status via webhook / return value).
        Payment payment = Payment.builder()
                .order(savedOrder)
                .provider("STRIPE")
                .paymentMethod(req.paymentMethod())
                .status(PaymentStatus.PENDING)
                .amount(savedOrder.getTotalAmount())
                .currencyCode(savedOrder.getCurrencyCode())
                .build();
        paymentRepository.save(payment);
        savedOrder.setPayment(payment);

        // 3. Close out the cart.
        cart.setStatus(CartStatus.CHECKED_OUT);
        cart.getItems().clear();

        // 4. Persist the checkout record linking cart -> order.
        Checkout checkout = Checkout.builder()
                .cart(cart)
                .customer(cart.getCustomer())
                .order(savedOrder)
                .status(CheckoutStatus.COMPLETED)
                .paymentMethod(req.paymentMethod())
                .idempotencyKey(req.idempotencyKey())
                .completedAt(LocalDateTime.now())
                .build();

        Checkout saved = checkoutRepository.save(checkout);
        return mapper.toDto(saved);
    }

    private String generateOrderNumber() {
        int year = Year.now().getValue();
        long rand = ThreadLocalRandom.current().nextLong(100_000, 999_999);
        return "ORD-%d-%06d".formatted(year, rand % 1_000_000);
    }
}
