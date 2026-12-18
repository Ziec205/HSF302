package com.morningleaf.mvc.dto.order.response;

import java.util.ArrayList;
import java.util.List;

/** One order card on the packing page: what to put in the bag before pressing "Ready". */
public class PackingOrderDTO {
    private final Integer orderId;
    private final String code;
    private final boolean delivery;
    private final String customerName;
    private final String note;
    private final List<PackingLineDTO> lines = new ArrayList<>();

    public PackingOrderDTO(Integer orderId, String code, boolean delivery, String customerName, String note) {
        this.orderId = orderId;
        this.code = code;
        this.delivery = delivery;
        this.customerName = customerName;
        this.note = note;
    }

    public int getTotalQuantity() {
        int total = 0;
        for (PackingLineDTO line : lines) {
            total = total + line.getQuantity();
        }
        return total;
    }

    /** True when the kitchen has made every dish of this order, so it can be packed. */
    public boolean isReady() {
        for (PackingLineDTO line : lines) {
            if (!line.isReady()) {
                return false;
            }
        }
        return true;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public String getCode() {
        return code;
    }

    public boolean isDelivery() {
        return delivery;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getNote() {
        return note;
    }

    public List<PackingLineDTO> getLines() {
        return lines;
    }
}
