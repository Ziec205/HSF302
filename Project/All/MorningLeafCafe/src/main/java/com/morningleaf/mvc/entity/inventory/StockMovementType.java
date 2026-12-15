package com.morningleaf.mvc.entity.inventory;

public enum StockMovementType {
    IMPORT("Import"),
    DISPOSE_DAMAGED("Dispose - damaged"),
    DISPOSE_EXPIRED("Dispose - expired"),
    ADJUST("Adjust"),
    ORDER_USE("Used by order"),
    ORDER_RETURN("Returned from order");

    private final String label;

    StockMovementType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** The types a Manager can record by hand; the order types are written by the system. */
    public boolean isManual() {
        if (this == ORDER_USE) {
            return false;
        }
        if (this == ORDER_RETURN) {
            return false;
        }
        return true;
    }
}
