package com.morningleaf.mvc.dto.order.response;

import com.morningleaf.mvc.entity.branch.PickupSlot;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Lightweight pickup slot option DTO for the recurring order form (F8). */
public class RecurringSlotOptionDTO {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final Integer slotId;
    private final String timeRange;

    public RecurringSlotOptionDTO(Integer slotId, String timeRange) {
        this.slotId = slotId;
        this.timeRange = timeRange;
    }

    public Integer getSlotId() {
        return slotId;
    }

    public String getTimeRange() {
        return timeRange;
    }

    public static RecurringSlotOptionDTO toDto(PickupSlot slot) {
        if (slot == null) {
            return new RecurringSlotOptionDTO(null, "");
        }
        String range = slot.getStartTime().format(TIME_FMT) + " – " + slot.getEndTime().format(TIME_FMT);
        return new RecurringSlotOptionDTO(slot.getSlotId(), range);
    }

    public PickupSlot toEntity() {
        PickupSlot slot = new PickupSlot();
        slot.setSlotId(slotId);
        if (timeRange != null && timeRange.contains("–")) {
            String[] parts = timeRange.split("–");
            if (parts.length == 2) {
                slot.setStartTime(LocalTime.parse(parts[0].trim(), TIME_FMT));
                slot.setEndTime(LocalTime.parse(parts[1].trim(), TIME_FMT));
            }
        }
        return slot;
    }
}
