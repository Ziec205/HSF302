package com.morningleaf.mvc.dto.order.request;

import java.io.Serializable;

/** One cart line: a menu item or a combo, with a quantity. */
public class CartLine implements Serializable {

    public enum Type { DISH, COMBO }

    private Type type;
    private Integer refId;
    private int quantity;

    public CartLine() {
    }

    public CartLine(Type type, Integer refId, int quantity) {
        this.type = type;
        this.refId = refId;
        this.quantity = quantity;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public Integer getRefId() {
        return refId;
    }

    public void setRefId(Integer refId) {
        this.refId = refId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
