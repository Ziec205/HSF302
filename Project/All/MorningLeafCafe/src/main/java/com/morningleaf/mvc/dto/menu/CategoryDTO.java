package com.morningleaf.mvc.dto.menu;

import com.morningleaf.mvc.entity.menu.CategoryType;
import jakarta.validation.constraints.*;

/** Create / edit a category FOOD or DRINK (F-AD03). */
public class CategoryDTO {

    private Integer categoryId;

    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Category name must not exceed 100 characters")
    private String categoryName;

    @NotNull(message = "Type is required")
    private CategoryType type;

    private boolean active = true;

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName == null ? null : categoryName.trim();
    }

    public CategoryType getType() {
        return type;
    }

    public void setType(CategoryType type) {
        this.type = type;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
