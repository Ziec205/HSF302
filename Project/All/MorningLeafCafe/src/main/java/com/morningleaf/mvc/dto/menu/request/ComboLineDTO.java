package com.morningleaf.mvc.dto.menu.request;

import jakarta.validation.constraints.*;

/** One item inside a combo. */
public class ComboLineDTO {

    private Integer dishId;

    @Min(value = 0, message = "Quantity cannot be negative")
    @Max(value = 10, message = "Quantity must be at most 10")
    private int quantity;

    public Integer getDishId() {
        return dishId;
    }

    public void setDishId(Integer dishId) {
        this.dishId = dishId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
