package com.morningleaf.mvc.entity.inventory;

public enum StockMovementType {
    IMPORT("Nhập kho"),
    DISPOSE_DAMAGED("Hủy - hư hỏng"),
    DISPOSE_EXPIRED("Hủy - hết hạn"),
    ADJUST("Điều chỉnh"),
    ORDER_USE("Dùng cho đơn"),
    ORDER_RETURN("Hoàn từ đơn");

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
