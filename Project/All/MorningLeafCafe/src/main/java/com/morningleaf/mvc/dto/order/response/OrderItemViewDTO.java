package com.morningleaf.mvc.dto.order.response;

import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import java.math.BigDecimal;

/** Read-only view DTO for a single dish or combo line inside an order. */
public class OrderItemViewDTO {

    private final String type;
    private final String name;
    private final int quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal lineTotal;

    public OrderItemViewDTO(String type, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        this.type = type;
        this.name = name;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    public static OrderItemViewDTO toDto(OrderDish dishLine) {
        String name = dishLine.getDish() != null ? dishLine.getDish().getDishName() : "Dish";
        return new OrderItemViewDTO("DISH", name, dishLine.getQuantity(), dishLine.getUnitPrice(), dishLine.getLineTotal());
    }

    public static OrderItemViewDTO toDto(OrderCombo comboLine) {
        String name = comboLine.getCombo() != null ? comboLine.getCombo().getComboName() : "Combo";
        BigDecimal total = comboLine.getUnitPrice().multiply(BigDecimal.valueOf(comboLine.getQuantity()));
        return new OrderItemViewDTO("COMBO", name, comboLine.getQuantity(), comboLine.getUnitPrice(), total);
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
