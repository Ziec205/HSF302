package com.morningleaf.mvc.entity.voucher;


/** State of a voucher issued to one customer. */
public enum CustomerVoucherStatus {
    AVAILABLE,
    USED,
    EXPIRED,
    REVOKED
}
