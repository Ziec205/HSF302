package com.morningleaf.mvc.dto.inventory.response;

import com.morningleaf.mvc.entity.inventory.StockMovement;

import java.time.LocalDateTime;

public class StockMovementViewDTO {
    private LocalDateTime createdAt;
    private String ingredientName;
    private String typeLabel;
    private boolean increase;
    private String changeText;
    private String balanceText;
    private String inputText;
    private String note;
    private String byName;
    private String orderCode;

    public static StockMovementViewDTO toDto(StockMovement movement) {
        String symbol = movement.getIngredient().getBaseUnit().getSymbol();
        StockMovementViewDTO dto = new StockMovementViewDTO();
        dto.createdAt = movement.getCreatedAt();
        dto.ingredientName = movement.getIngredient().getIngredientName();
        dto.typeLabel = movement.getMovementType().getLabel();
        dto.increase = movement.getChangeQty().signum() > 0;

        String sign = "";
        if (dto.increase) {
            sign = "+";
        }
        dto.changeText = sign + StockRowDTO.format(movement.getChangeQty()) + " " + symbol;
        dto.balanceText = StockRowDTO.format(movement.getBalanceAfter()) + " " + symbol;

        if (movement.getInputQuantity() != null && movement.getInputUnit() != null) {
            dto.inputText = StockRowDTO.format(movement.getInputQuantity()) + " " + movement.getInputUnit();
        }
        dto.note = movement.getNote();
        dto.byName = "Hệ thống";
        if (movement.getCreatedBy() != null) {
            dto.byName = movement.getCreatedBy().getFullName();
        }
        if (movement.getOrder() != null) {
            dto.orderCode = movement.getOrder().getCode();
        }
        return dto;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public boolean isIncrease() {
        return increase;
    }

    public String getChangeText() {
        return changeText;
    }

    public String getBalanceText() {
        return balanceText;
    }

    public String getInputText() {
        return inputText;
    }

    public String getNote() {
        return note;
    }

    public String getByName() {
        return byName;
    }

    public String getOrderCode() {
        return orderCode;
    }
}
