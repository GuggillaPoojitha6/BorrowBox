package com.borrowbox.service;

import com.borrowbox.dto.CategoryDtos;
import com.borrowbox.entity.Category;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ConflictException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.CategoryRepository;
import com.borrowbox.util.DtoMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final DtoMapper dtoMapper;

    public CategoryService(CategoryRepository categoryRepository, DtoMapper dtoMapper) {
        this.categoryRepository = categoryRepository;
        this.dtoMapper = dtoMapper;
    }

    public List<CategoryDtos.CategoryDto> getAllCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "categoryId"))
                .stream()
                .filter(Category::isActive)
                .map(dtoMapper::toCategoryDto)
                .toList();
    }

    public CategoryDtos.CategoryDto getCategoryById(Long categoryId) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        return dtoMapper.toCategoryDto(cat);
    }

    @Transactional
    public CategoryDtos.CategoryDto createCategory(CategoryDtos.CategoryRequest request) {
        String name = request.getCategoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(name)) {
            throw new ConflictException("Category already exists: " + name);
        }
        Category category = new Category();
        category.setCategoryName(name);
        category.setDescription(request.getDescription());
        category.setIcon(request.getIcon() != null && !request.getIcon().isBlank() ? request.getIcon().trim() : "box");
        category.setActive(request.isActive());
        return dtoMapper.toCategoryDto(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDtos.CategoryDto updateCategory(Long categoryId, CategoryDtos.CategoryRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        String name = request.getCategoryName().trim();
        categoryRepository.findByCategoryNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getCategoryId().equals(categoryId)) {
                throw new ConflictException("Category name already in use: " + name);
            }
        });
        category.setCategoryName(name);
        category.setDescription(request.getDescription());
        category.setActive(request.isActive());
        if (request.getIcon() != null && !request.getIcon().isBlank()) {
            category.setIcon(request.getIcon().trim());
        }
        return dtoMapper.toCategoryDto(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        try {
            categoryRepository.delete(category);
        } catch (Exception e) {
            throw new BadRequestException("Cannot delete category while items are assigned to it");
        }
    }
}
