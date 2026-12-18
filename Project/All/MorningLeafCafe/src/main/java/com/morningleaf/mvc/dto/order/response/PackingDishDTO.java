package com.morningleaf.mvc.dto.order.response;

/**
 * One dish of a slot on the packing page, next to the kitchen's count.
 * done = portions the kitchen marked as made; packed = portions already in orders past "Preparing";
 * waiting = portions the orders still being packed need.
 */
public class PackingDishDTO {
    private final Integer dishId;
    private final String dishName;
    private int done;
    private int packed;
    private int waiting;

    public PackingDishDTO(Integer dishId, String dishName) {
        this.dishId = dishId;
        this.dishName = dishName;
    }

    public void addPacked(int quantity) {
        this.packed = this.packed + quantity;
    }

    public void addWaiting(int quantity) {
        this.waiting = this.waiting + quantity;
    }

    /** Made portions not yet put in a ready order. Never below 0. */
    public int getAvailable() {
        return Math.max(0, done - packed);
    }

    /** True when the kitchen has made enough for every order still being packed. */
    public boolean isEnough() {
        return getAvailable() >= waiting;
    }

    /** Portions the slot needs in all: orders already packed plus orders being packed (same count as the kitchen board). */
    public int getNeeded() {
        return packed + waiting;
    }

    /** Portions the orders being packed still lack. */
    public int getShortage() {
        return Math.max(0, waiting - getAvailable());
    }

    public Integer getDishId() {
        return dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public int getDone() {
        return done;
    }

    public void setDone(int done) {
        this.done = done;
    }

    public int getPacked() {
        return packed;
    }

    public int getWaiting() {
        return waiting;
    }
}
