package com.morningleaf.mvc.dto.order.response;

/** One dish to pick up for an order on the packing page. A combo is split into its dishes, each line keeps the combo name. */
public class PackingLineDTO {
    private final Integer dishId;
    private final String dishName;
    private final int quantity;
    /** Name of the combo this dish belongs to, or null for a dish ordered on its own. */
    private final String comboName;
    /** True when the kitchen has made enough of this dish for this line (portions go to the oldest orders first). */
    private boolean ready;

    public PackingLineDTO(Integer dishId, String dishName, int quantity, String comboName) {
        this.dishId = dishId;
        this.dishName = dishName;
        this.quantity = quantity;
        this.comboName = comboName;
    }

    public Integer getDishId() {
        return dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getComboName() {
        return comboName;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }
}
