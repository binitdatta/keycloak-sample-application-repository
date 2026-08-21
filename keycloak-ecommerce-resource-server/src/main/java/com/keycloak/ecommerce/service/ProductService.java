package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.ProductCreateRequest;
import com.keycloak.ecommerce.dto.ProductDto;
import com.keycloak.ecommerce.dto.ProductUpdateRequest;
import com.keycloak.ecommerce.entity.Category;
import com.keycloak.ecommerce.entity.Product;
import com.keycloak.ecommerce.entity.ProductStatus;
import com.keycloak.ecommerce.entity.Tag;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.CategoryRepository;
import com.keycloak.ecommerce.repository.ProductRepository;
import com.keycloak.ecommerce.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final EntityMapper mapper;

    public Page<ProductDto> search(String name, Long categoryId, String status, Pageable pageable) {
        ProductStatus statusEnum = status != null ? ProductStatus.valueOf(status.toUpperCase()) : null;
        return productRepository.search(name, categoryId, statusEnum, pageable).map(mapper::toDto);
    }

    public ProductDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    public ProductDto findBySku(String sku) {
        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with sku: " + sku));
        return mapper.toDto(product);
    }

    @Transactional
    public ProductDto create(ProductCreateRequest req) {
        if (productRepository.existsBySku(req.sku())) {
            throw new BusinessRuleViolationException("A product with SKU '" + req.sku() + "' already exists");
        }
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> ResourceNotFoundException.of("Category", req.categoryId()));

        Product product = Product.builder()
                .category(category)
                .sku(req.sku())
                .name(req.name())
                .description(req.description())
                .price(req.price())
                .currencyCode(req.currencyCode())
                .stockQuantity(req.stockQuantity())
                .reorderLevel(req.reorderLevel() != null ? req.reorderLevel() : 10)
                .weightKg(req.weightKg())
                .status(req.stockQuantity() != null && req.stockQuantity() > 0 ? ProductStatus.ACTIVE : ProductStatus.OUT_OF_STOCK)
                .build();

        if (req.tagIds() != null && !req.tagIds().isEmpty()) {
            Set<Tag> tags = tagRepository.findByIdIn(req.tagIds());
            tags.forEach(product::addTag);
        }

        return mapper.toDto(productRepository.save(product));
    }

    @Transactional
    public ProductDto update(Long id, ProductUpdateRequest req) {
        Product product = getOrThrow(id);

        // Optimistic-lock check: caller must supply the version they last read.
        if (!product.getVersion().equals(req.version())) {
            throw new BusinessRuleViolationException(
                    "Product has been modified since it was last read (expected version " + req.version()
                            + ", actual " + product.getVersion() + ")");
        }

        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> ResourceNotFoundException.of("Category", req.categoryId()));

        product.setCategory(category);
        product.setName(req.name());
        product.setDescription(req.description());
        product.setPrice(req.price());
        product.setCurrencyCode(req.currencyCode());
        product.setStockQuantity(req.stockQuantity());
        if (req.reorderLevel() != null) product.setReorderLevel(req.reorderLevel());
        product.setStatus(ProductStatus.valueOf(req.status().toUpperCase()));
        product.setWeightKg(req.weightKg());

        if (req.tagIds() != null) {
            product.getTags().forEach(t -> t.getProducts().remove(product));
            product.getTags().clear();
            Set<Tag> tags = tagRepository.findByIdIn(req.tagIds());
            tags.forEach(product::addTag);
        }

        return mapper.toDto(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = getOrThrow(id);
        productRepository.delete(product);
    }

    /** Decrements stock; used by CheckoutService inside the order-placement transaction. */
    @Transactional
    public void reserveStock(Long productId, int quantity) {
        Product product = getOrThrow(productId);
        if (product.getStockQuantity() < quantity) {
            throw new BusinessRuleViolationException(
                    "Insufficient stock for product '" + product.getSku() + "': requested " + quantity
                            + ", available " + product.getStockQuantity());
        }
        product.setStockQuantity(product.getStockQuantity() - quantity);
        if (product.getStockQuantity() == 0) {
            product.setStatus(ProductStatus.OUT_OF_STOCK);
        }
    }

    private Product getOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Product", id));
    }
}
