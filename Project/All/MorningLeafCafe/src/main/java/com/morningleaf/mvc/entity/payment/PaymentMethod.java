package com.morningleaf.mvc.entity.payment;

import java.util.List;

/** How the customer pays. */
public enum PaymentMethod {
    CASH,
    BANK_TRANSFER,
    E_WALLET;

    /** Active payment options shown in UI (VietQR covers both bank transfers and e-wallets). */
    public static List<PaymentMethod> availableMethods() {
        return List.of(CASH, BANK_TRANSFER);
    }

    /** Maps legacy E_WALLET selections onto BANK_TRANSFER since both use the same VietQR flow. */
    public static PaymentMethod normalize(PaymentMethod method) {
        return method == E_WALLET ? BANK_TRANSFER : method;
    }
}
