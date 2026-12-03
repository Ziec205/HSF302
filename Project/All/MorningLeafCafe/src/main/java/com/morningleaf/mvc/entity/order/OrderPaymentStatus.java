package com.morningleaf.mvc.entity.order;


/** Money state of an order, including the refund flow (BR31). */
public enum OrderPaymentStatus {
    UNPAID,
    DEPOSIT_PAID,
    PAID,
    REFUND_PENDING,
    REFUNDED
}
