package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.dto.menu.request.CategoryDTO;
import com.morningleaf.mvc.entity.menu.Category;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.menu.CategoryRepository;
import com.morningleaf.mvc.service.menu.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public List<Category> findAll() {
        return categoryRepository.findAllByOrderByTypeAscCategoryNameAsc();
    }

    @Override
    public List<Category> findActive() {
        return categoryRepository.findByActiveTrueOrderByTypeAscCategoryNameAsc();
    }

    @Override
    public Category getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Không tìm thấy danh mục");
        }
        return categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
    }

    @Override
    @Transactional
    public Category save(CategoryDTO dto) {
        if (dto == null || dto.getCategoryName() == null || dto.getCategoryName().isBlank()
                || dto.getCategoryName().length() > 100 || dto.getType() == null
                || (dto.getDescription() != null && dto.getDescription().length() > 255)) {
            throw new BusinessException("Vui lòng nhập tên, loại và mô tả danh mục hợp lệ");
        }
        Integer id = dto.getCategoryId();
        Category category = id == null ? new Category() : getById(id);
        boolean duplicate = id == null ? categoryRepository.existsByCategoryName(dto.getCategoryName())
                : categoryRepository.existsByCategoryNameAndCategoryIdNot(dto.getCategoryName(), id);
        if (duplicate) {
            throw new BusinessException("Tên danh mục đã tồn tại");
        }
        category.setCategoryName(dto.getCategoryName());
        category.setType(dto.getType());
        category.setDescription(dto.getDescription());
        return categoryRepository.save(category);
    }

    @Override
    @Transactional
    public void toggleActive(Integer id) {
        Category category = getById(id);
        category.setActive(!category.isActive());
    }

    @Override
    public CategoryDTO toDto(Category category) {
        CategoryDTO dto = new CategoryDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setCategoryName(category.getCategoryName());
        dto.setType(category.getType());
        dto.setDescription(category.getDescription());
        dto.setActive(category.isActive());
        return dto;
    }
}
