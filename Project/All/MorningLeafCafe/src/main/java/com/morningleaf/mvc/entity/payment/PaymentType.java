package com.morningleaf.mvc.entity.payment;


/** What a payment row stands for. REFUND rows give money back. */
public enum PaymentType {
    DEPOSIT,
    FULL,
    REMAINING,
    REFUND
}
