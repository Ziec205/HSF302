package com.morningleaf.mvc.entity.order;

/**
 * Why a delivery failed. Whose fault it is decides the refund:
 * the store's fault -> everything back plus a compensation voucher;
 * the customer's fault -> the food is refunded, the delivery fee is kept and it counts as a no-show.
 */
public enum DeliveryFailReason {
    STORE_ISSUE("Store could not deliver (vehicle, staff, weather)", true),
    RECIPIENT_UNREACHABLE("Recipient could not be reached", false),
    WRONG_ADDRESS("Wrong or incomplete address", false),
    RECIPIENT_REFUSED("Recipient refused the order", false);

    private final String label;
    private final boolean storeFault;

    DeliveryFailReason(String label, boolean storeFault) {
        this.label = label;
        this.storeFault = storeFault;
    }

    public String getLabel() {
        return label;
    }

    public boolean isStoreFault() {
        return storeFault;
    }
}
