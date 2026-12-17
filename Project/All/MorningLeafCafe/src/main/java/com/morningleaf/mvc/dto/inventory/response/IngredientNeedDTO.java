package com.morningleaf.mvc.dto.inventory.response;

import java.math.BigDecimal;

/** One ingredient: how much some dishes need (base unit) and how much the branch has. */
public class IngredientNeedDTO {
    private Integer ingredientId;
    private String ingredientName;
    private String unitSymbol;
    private BigDecimal needed;
    private BigDecimal inStock;

    public IngredientNeedDTO(Integer ingredientId, String ingredientName, String unitSymbol, BigDecimal needed, BigDecimal inStock) {
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unitSymbol = unitSymbol;
        this.needed = needed;
        this.inStock = inStock;
    }

    public boolean isShort() {
        return needed.compareTo(inStock) > 0;
    }

    /** How much is missing. 0 when the stock is enough. */
    public BigDecimal getShortage() {
        if (!isShort()) {
            return BigDecimal.ZERO;
        }
        return needed.subtract(inStock);
    }

    public String getNeededText() {
        return StockRowDTO.format(needed) + " " + unitSymbol;
    }

    public String getInStockText() {
        return StockRowDTO.format(inStock) + " " + unitSymbol;
    }

    public String getShortageText() {
        return StockRowDTO.format(getShortage()) + " " + unitSymbol;
    }

    public Integer getIngredientId() {
        return ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public String getUnitSymbol() {
        return unitSymbol;
    }

    public BigDecimal getNeeded() {
        return needed;
    }

    public BigDecimal getInStock() {
        return inStock;
    }
}