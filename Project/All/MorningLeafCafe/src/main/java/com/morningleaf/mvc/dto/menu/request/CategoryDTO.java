package com.morningleaf.mvc.dto.menu.request;

import com.morningleaf.mvc.entity.menu.CategoryType;
import jakarta.validation.constraints.*;

/** Create / edit a category FOOD or DRINK (F-AD03). */
public class CategoryDTO {

    private Integer categoryId;

    @NotBlank(message = "Vui lòng nhập tên danh mục")
    @Size(max = 100, message = "Tên danh mục không được quá 100 ký tự")
    private String categoryName;

    @NotNull(message = "Vui lòng chọn loại")
    private CategoryType type;

    @Size(max = 255, message = "Mô tả không được quá 255 ký tự")
    private String description;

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
