package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.CategoryDto;
import com.keycloak.ecommerce.entity.Category;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final EntityMapper mapper;

    public List<CategoryDto> findAll() {
        return categoryRepository.findAll().stream().map(mapper::toDto).toList();
    }

    public CategoryDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    @Transactional
    public CategoryDto create(CategoryDto dto) {
        Category parent = dto.parentId() != null ? getOrThrow(dto.parentId()) : null;
        Category category = Category.builder()
                .parent(parent)
                .name(dto.name())
                .slug(dto.slug())
                .description(dto.description())
                .active(true)
                .build();
        return mapper.toDto(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDto update(Long id, CategoryDto dto) {
        Category category = getOrThrow(id);
        Category parent = dto.parentId() != null ? getOrThrow(dto.parentId()) : null;
        category.setParent(parent);
        category.setName(dto.name());
        category.setSlug(dto.slug());
        category.setDescription(dto.description());
        category.setActive(dto.active());
        return mapper.toDto(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = getOrThrow(id);
        categoryRepository.delete(category);
    }

    private Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Category", id));
    }
}
