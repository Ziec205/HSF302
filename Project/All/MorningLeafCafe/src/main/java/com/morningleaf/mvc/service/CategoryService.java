package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.util.List;

/** Categories of type FOOD / DRINK (F-AD03, BR06). */
public interface CategoryService {

    List<Category> findAll();

    List<Category> findActive();

    Category getById(Integer id);

    Category save(CategoryDTO dto);

    void toggleActive(Integer id);

    CategoryDTO toDto(Category category);
}
