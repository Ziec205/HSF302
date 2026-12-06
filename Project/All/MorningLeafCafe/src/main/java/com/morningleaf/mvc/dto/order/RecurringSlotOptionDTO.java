package com.morningleaf.mvc.dto.order;

/** Lightweight pickup slot option DTO for the recurring order form (F8). */
public class RecurringSlotOptionDTO {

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
}
