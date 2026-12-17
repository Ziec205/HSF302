package com.morningleaf.mvc.dto.inventory.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Form DTO for adding a Tier 2 Item-Specific packaging unit conversion for an Ingredient. */
public class IngredientConversionDTO {

    private Integer conversionId;

    private Integer ingredientId;

    @NotBlank(message = "Vui lòng nhập tên đơn vị đóng gói")
    @Size(max = 50, message = "Tên đơn vị không được quá 50 ký tự")
    private String unitName;

    @NotNull(message = "Vui lòng nhập hệ số quy đổi")
    @DecimalMin(value = "0.000001", message = "Hệ số quy đổi phải lớn hơn 0")
    private BigDecimal toBaseFactor;

    public Integer getConversionId() {
        return conversionId;
    }

    public void setConversionId(Integer conversionId) {
        this.conversionId = conversionId;
    }

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName == null ? null : unitName.trim();
    }

    public BigDecimal getToBaseFactor() {
        return toBaseFactor;
    }

    public void setToBaseFactor(BigDecimal toBaseFactor) {
        this.toBaseFactor = toBaseFactor;
    }
}
