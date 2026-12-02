package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Integer> {

    List<Category> findAllByOrderByTypeAscCategoryNameAsc();

    List<Category> findByActiveTrueOrderByTypeAscCategoryNameAsc();

    boolean existsByCategoryName(String categoryName);

    boolean existsByCategoryNameAndCategoryIdNot(String categoryName, Integer categoryId);
}
