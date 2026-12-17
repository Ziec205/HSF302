package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.CategoryDTO;
import com.morningleaf.mvc.entity.menu.Category;
import java.util.List;

public interface CategoryService {

    List<Category> findAll();

    List<Category> findActive();

    Category getById(Integer id);

    Category save(CategoryDTO dto);

    void toggleActive(Integer id);

    CategoryDTO toDto(Category category);
}
