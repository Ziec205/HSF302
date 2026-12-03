package com.morningleaf.mvc.entity.payment;


/** State of one payment or refund transaction. */
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED
}
