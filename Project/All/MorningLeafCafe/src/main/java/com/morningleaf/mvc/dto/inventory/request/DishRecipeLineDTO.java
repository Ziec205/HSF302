package com.morningleaf.mvc.dto.inventory.request;

import java.math.BigDecimal;

/** One ingredient line inside a dish recipe form. */
public class DishRecipeLineDTO {

    private Integer ingredientId;
    private BigDecimal quantity;
    /** "U:<unitId>" for Global Unit or "C:<conversionId>" for Item-Specific Conversion. */
    private String unitKey;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnitKey() {
        return unitKey;
    }

    public void setUnitKey(String unitKey) {
        this.unitKey = unitKey == null ? null : unitKey.trim();
    }
}
