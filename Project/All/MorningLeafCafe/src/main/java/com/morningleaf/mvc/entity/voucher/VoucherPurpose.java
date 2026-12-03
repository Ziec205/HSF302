package com.morningleaf.mvc.entity.voucher;


/** Why the voucher exists; the system issues the last three automatically (BR29-BR31). */
public enum VoucherPurpose {
    GENERAL,
    PRE_ORDER,
    LATE_COMPENSATION,
    CANCEL_COMPENSATION
}
