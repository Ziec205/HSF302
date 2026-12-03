package com.morningleaf.mvc.dto.branch;

import com.morningleaf.mvc.entity.branch.PickupSlot;


/** A pickup slot on a given date with the capacity still free (BR11). */
public class SlotView {

    private final PickupSlot slot;
    private final long usedItems;
    private final long usedOrders;
    private final boolean bookable;
    private final String reason;

    public SlotView(PickupSlot slot, long usedItems, long usedOrders, boolean bookable, String reason) {
        this.slot = slot;
        this.usedItems = usedItems;
        this.usedOrders = usedOrders;
        this.bookable = bookable;
        this.reason = reason;
    }

    public PickupSlot getSlot() {
        return slot;
    }

    public long getUsedItems() {
        return usedItems;
    }

    public long getUsedOrders() {
        return usedOrders;
    }

    public long getRemainingItems() {
        return Math.max(0, slot.getMaxItems() - usedItems);
    }

    public long getRemainingOrders() {
        return Math.max(0, slot.getMaxOrders() - usedOrders);
    }

    public boolean isBookable() {
        return bookable;
    }

    /** Why the slot cannot be booked (full, too late...), or null. */
    public String getReason() {
        return reason;
    }
}
