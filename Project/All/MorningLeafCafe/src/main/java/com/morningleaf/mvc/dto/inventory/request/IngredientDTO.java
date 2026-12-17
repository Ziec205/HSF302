package com.morningleaf.mvc.dto.inventory.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Form DTO for creating or editing a system-wide Ingredient. */
public class IngredientDTO {

    private Integer ingredientId;

    @NotBlank(message = "Vui lòng nhập tên nguyên liệu")
    @Size(max = 100, message = "Tên nguyên liệu không được quá 100 ký tự")
    private String ingredientName;

    @NotNull(message = "Vui lòng chọn đơn vị gốc")
    private Integer baseUnitId;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName == null ? null : ingredientName.trim();
    }

    public Integer getBaseUnitId() {
        return baseUnitId;
    }

    public void setBaseUnitId(Integer baseUnitId) {
        this.baseUnitId = baseUnitId;
    }
}
