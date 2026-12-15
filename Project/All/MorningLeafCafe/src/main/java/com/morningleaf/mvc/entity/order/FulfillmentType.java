package com.morningleaf.mvc.entity.order;

/** How the customer receives the order. */
public enum FulfillmentType {
    PICKUP("Pickup"),
    DELIVERY("Delivery");

    private final String label;

    FulfillmentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
