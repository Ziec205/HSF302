package com.morningleaf.mvc.dto.order.response;

/** One dish on the kitchen board: how many portions are needed for a slot and how many are made. */
public class KitchenRowDTO {
    private Integer slotId;
    private Integer dishId;
    private String dishName;
    private int needed;
    private int done;
    private boolean canUndo;

    public KitchenRowDTO(Integer slotId, Integer dishId, String dishName) {
        this.slotId = slotId;
        this.dishId = dishId;
        this.dishName = dishName;
    }

    public void addNeeded(int quantity) {
        this.needed = this.needed + quantity;
    }

    /** Portions still to make. Never below 0. */
    public int getRemaining() {
        if (done >= needed) {
            return 0;
        }
        return needed - done;
    }

    /** Portions made but no longer needed (an order was cancelled after the kitchen clicked Done). */
    public int getExtra() {
        if (done <= needed) {
            return 0;
        }
        return done - needed;
    }

    public boolean isFinished() {
        return done >= needed;
    }

    public Integer getSlotId() {
        return slotId;
    }

    public Integer getDishId() {
        return dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public int getNeeded() {
        return needed;
    }

    public int getDone() {
        return done;
    }

    public void setDone(int done) {
        this.done = done;
    }

    public boolean isCanUndo() {
        return canUndo;
    }

    public void setCanUndo(boolean canUndo) {
        this.canUndo = canUndo;
    }
}
