package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.TagDto;
import com.keycloak.ecommerce.entity.Tag;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final EntityMapper mapper;

    public List<TagDto> findAll() {
        return tagRepository.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional
    public TagDto create(TagDto dto) {
        Tag tag = Tag.builder().name(dto.name()).slug(dto.slug()).build();
        return mapper.toDto(tagRepository.save(tag));
    }

    @Transactional
    public void delete(Long id) {
        if (!tagRepository.existsById(id)) throw ResourceNotFoundException.of("Tag", id);
        tagRepository.deleteById(id);
    }
}
