package com.morningleaf.mvc.dto;

import jakarta.validation.constraints.*;

/** One item inside a combo. */
public class ComboLineDTO {

    private Integer itemId;

    @Min(value = 0, message = "Quantity cannot be negative")
    @Max(value = 10, message = "Quantity must be at most 10")
    private int quantity;

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
