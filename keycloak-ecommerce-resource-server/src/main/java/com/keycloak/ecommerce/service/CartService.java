package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.AddCartItemRequest;
import com.keycloak.ecommerce.dto.CartDto;
import com.keycloak.ecommerce.dto.UpdateCartItemRequest;
import com.keycloak.ecommerce.entity.Cart;
import com.keycloak.ecommerce.entity.CartItem;
import com.keycloak.ecommerce.entity.CartStatus;
import com.keycloak.ecommerce.entity.Product;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.CartItemRepository;
import com.keycloak.ecommerce.repository.CartRepository;
import com.keycloak.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final EntityMapper mapper;

    public CartDto findByCustomerId(Long customerId) {
        return mapper.toDto(getCartOrThrow(customerId));
    }

    @Transactional
    public CartDto addItem(Long customerId, AddCartItemRequest req) {
        Cart cart = getCartOrThrow(customerId);
        assertCartIsOpen(cart);

        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> ResourceNotFoundException.of("Product", req.productId()));

        if (product.getStockQuantity() < req.quantity()) {
            throw new BusinessRuleViolationException(
                    "Insufficient stock for '" + product.getSku() + "': available " + product.getStockQuantity());
        }

        CartItem existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElse(null);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + req.quantity());
            existing.setUnitPriceSnapshot(product.getPrice());
        } else {
            CartItem item = CartItem.builder()
                    .product(product)
                    .quantity(req.quantity())
                    .unitPriceSnapshot(product.getPrice())
                    .build();
            cart.addItem(item);
        }
        return mapper.toDto(cart);
    }

    @Transactional
    public CartDto updateItemQuantity(Long customerId, Long cartItemId, UpdateCartItemRequest req) {
        Cart cart = getCartOrThrow(customerId);
        assertCartIsOpen(cart);
        CartItem item = findItemOrThrow(cart, cartItemId);
        item.setQuantity(req.quantity());
        return mapper.toDto(cart);
    }

    @Transactional
    public CartDto removeItem(Long customerId, Long cartItemId) {
        Cart cart = getCartOrThrow(customerId);
        assertCartIsOpen(cart);
        CartItem item = findItemOrThrow(cart, cartItemId);
        cart.getItems().remove(item);
        return mapper.toDto(cart);
    }

    @Transactional
    public void clear(Long customerId) {
        Cart cart = getCartOrThrow(customerId);
        assertCartIsOpen(cart);
        cart.getItems().clear();
    }

    private CartItem findItemOrThrow(Cart cart, Long cartItemId) {
        return cart.getItems().stream()
                .filter(i -> i.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> ResourceNotFoundException.of("CartItem", cartItemId));
    }

    private void assertCartIsOpen(Cart cart) {
        if (cart.getStatus() != CartStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Cart is " + cart.getStatus() + " and can no longer be modified");
        }
    }

    private Cart getCartOrThrow(Long customerId) {
        return cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("No cart found for customer id: " + customerId));
    }
}
