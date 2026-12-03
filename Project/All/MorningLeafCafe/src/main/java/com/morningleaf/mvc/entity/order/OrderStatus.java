package com.morningleaf.mvc.entity.order;

import java.util.EnumSet;
import java.util.Set;

/** Order workflow (BR17: status only moves forward). */
public enum OrderStatus {
    AWAITING_APPROVAL("Awaiting approval"),
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    PREPARING("Preparing"),
    READY("Ready"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected"),
    NO_SHOW("No-show"),
    EXPIRED("Expired");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Statuses that still occupy pickup-slot capacity and count as "active" for a customer. */
    public static final Set<OrderStatus> ACTIVE = EnumSet.of(AWAITING_APPROVAL, PENDING, CONFIRMED, PREPARING, READY);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** Allowed next statuses. CONFIRMED/PREPARING may still be CANCELLED by the store (branch closed, out of stock). */
    public Set<OrderStatus> next() {
        return switch (this) {
            case AWAITING_APPROVAL, PENDING -> EnumSet.of(CONFIRMED, REJECTED, CANCELLED, EXPIRED);
            case CONFIRMED -> EnumSet.of(PREPARING, CANCELLED);
            case PREPARING -> EnumSet.of(READY, CANCELLED);
            case READY -> EnumSet.of(COMPLETED, NO_SHOW);
            default -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canMoveTo(OrderStatus target) {
        return next().contains(target);
    }
}
