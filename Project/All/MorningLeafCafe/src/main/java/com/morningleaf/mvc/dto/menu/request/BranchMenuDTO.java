package com.morningleaf.mvc.dto.menu.request;

import jakarta.validation.constraints.*;

/** Add / update an item the branch sells (F-BM02). */
public class BranchMenuDTO {

    @NotNull(message = "Vui lòng chọn món")
    private Integer dishId;

    @Min(value = 0, message = "Số phần mỗi ngày không được âm")
    @Max(value = 1000, message = "Số phần mỗi ngày tối đa là 1000")
    private int dailyQuota = 50;

    private boolean available = true;

    public Integer getDishId() {
        return dishId;
    }

    public void setDishId(Integer dishId) {
        this.dishId = dishId;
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
