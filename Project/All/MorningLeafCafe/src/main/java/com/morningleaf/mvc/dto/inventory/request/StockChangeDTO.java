package com.morningleaf.mvc.dto.inventory.request;

import com.morningleaf.mvc.entity.inventory.StockMovementType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class StockChangeDTO {

    @NotNull(message = "Please choose an ingredient.")
    private Integer ingredientId;

    @NotNull(message = "Please choose what happened.")
    private StockMovementType movementType;

    @NotNull(message = "Please enter a quantity.")
    @DecimalMin(value = "0", message = "Quantity cannot be negative.")
    @Digits(integer = 9, fraction = 3, message = "Quantity: up to 9 digits and 3 decimals.")
    private BigDecimal quantity;

    @NotBlank(message = "Please choose a unit.")
    private String unitKey;

    @Size(max = 255, message = "Note must not exceed 255 characters.")
    private String note;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public StockMovementType getMovementType() {
        return movementType;
    }

    public void setMovementType(StockMovementType movementType) {
        this.movementType = movementType;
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
        this.unitKey = unitKey;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
