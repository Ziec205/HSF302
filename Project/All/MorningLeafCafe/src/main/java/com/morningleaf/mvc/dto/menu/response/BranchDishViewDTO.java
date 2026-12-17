package com.morningleaf.mvc.dto.menu.response;

import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Dish;

import java.math.BigDecimal;

public class BranchDishViewDTO {
    private Integer branchDishId;
    private Integer dishId;
    private String dishName;
    private String categoryName;
    private BigDecimal price;
    private int dailyQuota;
    private int remainingToday;
    private boolean available;
    private boolean hiddenByAdmin;

    public static BranchDishViewDTO fromDish(Dish dish) {
        BranchDishViewDTO dto = new BranchDishViewDTO();
        dto.dishId = dish.getDishId();
        dto.dishName = dish.getDishName();
        dto.categoryName = dish.getCategory().getCategoryName();
        dto.price = dish.getPrice();

        dto.hiddenByAdmin = !dish.isActive();
        if (!dish.getCategory().isActive()) {
            dto.hiddenByAdmin = true;
        }
        return dto;
    }

    public static BranchDishViewDTO toDto(BranchDish branchDish, int remainingToday) {
        BranchDishViewDTO dto = fromDish(branchDish.getDish());
        dto.branchDishId = branchDish.getId();
        dto.dailyQuota = branchDish.getDailyQuota();
        dto.remainingToday = remainingToday;
        dto.available = branchDish.isAvailable();
        return dto;
    }

    public Integer getBranchDishId() {
        return branchDishId;
    }

    public Integer getDishId() {
        return dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getDailyQuota() {
        return dailyQuota;
    }

    public int getRemainingToday() {
        return remainingToday;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isHiddenByAdmin() {
        return hiddenByAdmin;
    }
}
