package com.morningleaf.mvc.dto.inventory.response;

import com.morningleaf.mvc.entity.inventory.BranchIngredient;
import com.morningleaf.mvc.entity.inventory.Ingredient;

import java.math.BigDecimal;

public class StockRowDTO {
    private Integer ingredientId;
    private String ingredientName;
    private String baseSymbol;
    private BigDecimal quantity;
    private BigDecimal minQuantity;

    //Stock is null when the branch never had this ingredient: it counts as 0
    public static StockRowDTO toDto(Ingredient ingredient, BranchIngredient stock) {
        StockRowDTO dto = new StockRowDTO();
        dto.ingredientId = ingredient.getIngredientId();
        dto.ingredientName = ingredient.getIngredientName();
        dto.baseSymbol = ingredient.getBaseUnit().getSymbol();
        dto.quantity = BigDecimal.ZERO;
        dto.minQuantity = BigDecimal.ZERO;
        if (stock != null) {
            dto.quantity = stock.getQuantity();
            dto.minQuantity = stock.getMinQuantity();
        }
        return dto;
    }

    /** 6840.000000 -> "6840", 0.500000 -> "0.5" */
    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        return amount.stripTrailingZeros().toPlainString();
    }

    public Integer getIngredientId() {
        return ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public String getBaseSymbol() {
        return baseSymbol;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getMinQuantity() {
        return minQuantity;
    }

    public String getQuantityText() {
        return format(quantity) + " " + baseSymbol;
    }

    public String getMinQuantityText() {
        return format(minQuantity) + " " + baseSymbol;
    }

    public boolean isOutOfStock() {
        return quantity.signum() == 0;
    }

    public boolean isLow() {
        return quantity.compareTo(minQuantity) < 0;
    }
}
