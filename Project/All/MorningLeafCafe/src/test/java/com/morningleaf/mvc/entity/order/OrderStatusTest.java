package com.morningleaf.mvc.entity.order;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

/** Order workflow (BR17): which status an order may move to next. */
class OrderStatusTest {

    @Test
    void pickupOrderGoesForwardStepByStep() {
        assertTrue(OrderStatus.PENDING.canMoveTo(OrderStatus.CONFIRMED, FulfillmentType.PICKUP));
        assertTrue(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.PREPARING, FulfillmentType.PICKUP));
        assertTrue(OrderStatus.PREPARING.canMoveTo(OrderStatus.READY, FulfillmentType.PICKUP));
        assertTrue(OrderStatus.READY.canMoveTo(OrderStatus.COMPLETED, FulfillmentType.PICKUP));
        assertTrue(OrderStatus.READY.canMoveTo(OrderStatus.NO_SHOW, FulfillmentType.PICKUP));
    }

    @Test
    void deliveryOrderLeavesWithAShipper() {
        assertTrue(OrderStatus.READY.canMoveTo(OrderStatus.OUT_FOR_DELIVERY, FulfillmentType.DELIVERY));
        assertTrue(OrderStatus.OUT_FOR_DELIVERY.canMoveTo(OrderStatus.DELIVERED, FulfillmentType.DELIVERY));
        assertTrue(OrderStatus.OUT_FOR_DELIVERY.canMoveTo(OrderStatus.DELIVERY_FAILED, FulfillmentType.DELIVERY));
    }

    @Test
    void pickupAndDeliveryEndDifferently() {
        // A pickup order is never handed to a shipper, a delivery order is never collected at the counter.
        assertFalse(OrderStatus.READY.canMoveTo(OrderStatus.OUT_FOR_DELIVERY, FulfillmentType.PICKUP));
        assertFalse(OrderStatus.READY.canMoveTo(OrderStatus.COMPLETED, FulfillmentType.DELIVERY));
        assertFalse(OrderStatus.READY.canMoveTo(OrderStatus.NO_SHOW, FulfillmentType.DELIVERY));
        assertTrue(OrderStatus.OUT_FOR_DELIVERY.next(FulfillmentType.PICKUP).isEmpty());
    }

    @Test
    void cannotSkipOrGoBack() {
        assertFalse(OrderStatus.PENDING.canMoveTo(OrderStatus.READY, FulfillmentType.PICKUP));
        assertFalse(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.COMPLETED, FulfillmentType.PICKUP));
        assertFalse(OrderStatus.READY.canMoveTo(OrderStatus.PREPARING, FulfillmentType.PICKUP));
        assertFalse(OrderStatus.PREPARING.canMoveTo(OrderStatus.CONFIRMED, FulfillmentType.PICKUP));
    }

    @Test
    void storeMayCancelUntilTheOrderIsReady() {
        assertTrue(OrderStatus.PENDING.canMoveTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.PREPARING.canMoveTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.READY.canMoveTo(OrderStatus.CANCELLED));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class,
            names = {"COMPLETED", "DELIVERED", "DELIVERY_FAILED", "CANCELLED", "REJECTED", "NO_SHOW", "EXPIRED"})
    void finalStatusHasNoNextStep(OrderStatus status) {
        assertTrue(status.next(FulfillmentType.PICKUP).isEmpty());
        assertTrue(status.next(FulfillmentType.DELIVERY).isEmpty());
    }

    @Test
    void activeAndFinishedStatuses() {
        assertTrue(OrderStatus.PREPARING.isActive());
        assertFalse(OrderStatus.CANCELLED.isActive());
        assertTrue(OrderStatus.COMPLETED.isFinished());
        assertTrue(OrderStatus.DELIVERED.isFinished());
        assertFalse(OrderStatus.READY.isFinished());
    }

    @Test
    void orderUsesItsOwnFulfillmentType() {
        Order order = new Order();
        order.setStatus(OrderStatus.READY);
        order.setFulfillmentType(FulfillmentType.DELIVERY);
        assertTrue(order.canMoveTo(OrderStatus.OUT_FOR_DELIVERY));
        assertFalse(order.canMoveTo(OrderStatus.COMPLETED));
    }
}
