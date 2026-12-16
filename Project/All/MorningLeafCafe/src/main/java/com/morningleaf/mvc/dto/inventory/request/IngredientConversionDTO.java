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

    @NotBlank(message = "Packaging unit name is required")
    @Size(max = 50, message = "Unit name must not exceed 50 characters")
    private String unitName;

    @NotNull(message = "Conversion factor is required")
    @DecimalMin(value = "0.000001", message = "Conversion factor must be greater than 0")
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
