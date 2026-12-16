package com.morningleaf.mvc.entity.order;

public enum DeliveryFailReason {
    CUSTOMER_UNREACHABLE("Không liên lạc được khách", false),
    WRONG_ADDRESS("Địa chỉ sai hoặc thiếu", false),
    CUSTOMER_REFUSED("Khách từ chối nhận", false),
    DAMAGED_IN_TRANSIT("Hàng hỏng khi vận chuyển", true),
    STORE_ISSUE("Lỗi của quán hoặc shipper", true);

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
