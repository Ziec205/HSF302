package com.morningleaf.mvc.dto.order.response;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One pickup day and slot on the packing page: the orders to pack and the kitchen's count of each dish. */
public class PackingSlotDTO {
    private final LocalDate day;
    private final Integer slotId;
    private final String slotLabel;
    private final List<PackingOrderDTO> orders = new ArrayList<>();
    private final List<PackingDishDTO> dishes = new ArrayList<>();

    public PackingSlotDTO(LocalDate day, Integer slotId, String slotLabel) {
        this.day = day;
        this.slotId = slotId;
        this.slotLabel = slotLabel;
    }

    public LocalDate getDay() {
        return day;
    }

    public Integer getSlotId() {
        return slotId;
    }

    public String getSlotLabel() {
        return slotLabel;
    }

    public List<PackingOrderDTO> getOrders() {
        return orders;
    }

    public List<PackingDishDTO> getDishes() {
        return dishes;
    }
}
