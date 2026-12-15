package com.morningleaf.mvc.entity.order;

public enum DeliveryFailReason {
    CUSTOMER_UNREACHABLE("Customer unreachable", false),
    WRONG_ADDRESS("Wrong or incomplete address", false),
    CUSTOMER_REFUSED("Customer refused order", false),
    DAMAGED_IN_TRANSIT("Order damaged in transit", true),
    STORE_ISSUE("Store / shipper issue", true);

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
