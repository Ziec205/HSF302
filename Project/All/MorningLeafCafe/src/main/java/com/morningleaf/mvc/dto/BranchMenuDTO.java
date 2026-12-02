package com.morningleaf.mvc.dto;

import jakarta.validation.constraints.*;

/** Add / update an item the branch sells (F-BM02). */
public class BranchMenuDTO {

    @NotNull(message = "Item is required")
    private Integer itemId;

    @Min(value = 0, message = "Daily quota cannot be negative")
    @Max(value = 1000, message = "Daily quota must be at most 1000")
    private int dailyQuota = 50;

    private boolean available = true;

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public int getDailyQuota() {
        return dailyQuota;
    }

    public void setDailyQuota(int dailyQuota) {
        this.dailyQuota = dailyQuota;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
