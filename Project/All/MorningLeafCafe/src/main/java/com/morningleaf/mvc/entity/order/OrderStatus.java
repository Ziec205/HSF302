package com.morningleaf.mvc.entity.order;

import java.util.EnumSet;
import java.util.Set;

/** Order workflow (BR17: status only moves forward). */
public enum OrderStatus {
    AWAITING_APPROVAL("Chờ duyệt"),
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PREPARING("Đang chuẩn bị"),
    READY("Sẵn sàng"),
    OUT_FOR_DELIVERY("Đang giao"),
    DELIVERED("Đã giao"),
    DELIVERY_FAILED("Giao thất bại"),
    COMPLETED("Hoàn thành"),
    CANCELLED("Đã hủy"),
    REJECTED("Bị từ chối"),
    NO_SHOW("Không đến nhận"),
    EXPIRED("Hết hạn");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Statuses that still occupy pickup-slot capacity and count as "active" for a customer. */
    public static final Set<OrderStatus> ACTIVE =
            EnumSet.of(AWAITING_APPROVAL, PENDING, CONFIRMED, PREPARING, READY, OUT_FOR_DELIVERY);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** The customer received the order: picked up (COMPLETED) or delivered (DELIVERED). Revenue is recognized here. */
    public static final Set<OrderStatus> FINISHED = EnumSet.of(COMPLETED, DELIVERED);

    public boolean isFinished() {
        return FINISHED.contains(this);
    }

    /** Allowed next statuses of a pickup order. */
    public Set<OrderStatus> next() {
        return next(FulfillmentType.PICKUP);
    }

    /**
     * Allowed next statuses. CONFIRMED/PREPARING may still be CANCELLED by the store (branch closed, out of stock).
     * A pickup order ends at the counter (COMPLETED / NO_SHOW); a delivery order leaves with a shipper
     * (OUT_FOR_DELIVERY) and ends DELIVERED or DELIVERY_FAILED.
     */
    public Set<OrderStatus> next(FulfillmentType type) {
        boolean delivery = type == FulfillmentType.DELIVERY;
        return switch (this) {
            case AWAITING_APPROVAL, PENDING -> EnumSet.of(CONFIRMED, REJECTED, CANCELLED, EXPIRED);
            case CONFIRMED -> EnumSet.of(PREPARING, CANCELLED);
            case PREPARING -> EnumSet.of(READY, CANCELLED);
            case READY -> delivery ? EnumSet.of(OUT_FOR_DELIVERY) : EnumSet.of(COMPLETED, NO_SHOW);
            case OUT_FOR_DELIVERY -> delivery ? EnumSet.of(DELIVERED, DELIVERY_FAILED) : EnumSet.noneOf(OrderStatus.class);
            default -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canMoveTo(OrderStatus target) {
        return next().contains(target);
    }

    public boolean canMoveTo(OrderStatus target, FulfillmentType type) {
        return next(type).contains(target);
    }
}
