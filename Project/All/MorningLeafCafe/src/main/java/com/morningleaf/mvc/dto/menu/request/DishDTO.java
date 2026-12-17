package com.morningleaf.mvc.dto.menu.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Create / edit a dish in the system catalogue (F-AD04). */
public class DishDTO {

    private Integer dishId;

    @NotBlank(message = "Vui lòng nhập tên món")
    @Size(max = 100, message = "Tên món không được quá 100 ký tự")
    private String dishName;

    @Size(max = 500, message = "Mô tả không được quá 500 ký tự")
    private String description;

    @NotNull(message = "Vui lòng nhập giá")
    @DecimalMin(value = "0", inclusive = false, message = "Giá phải lớn hơn 0")
    @Digits(integer = 8, fraction = 2, message = "Giá tối đa 2 số lẻ")
    private BigDecimal price;

    @Size(max = 500, message = "Đường dẫn ảnh quá dài")
    private String thumbnailUrl;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Integer categoryId;

    private boolean active = true;

    public Integer getDishId() {
        return dishId;
    }

    public void setDishId(Integer dishId) {
        this.dishId = dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public void setDishName(String dishName) {
        this.dishName = dishName == null ? null : dishName.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl == null ? null : thumbnailUrl.trim();
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
