package com.morningleaf.mvc.dto.order.request;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Shopping cart kept in the HTTP session. A cart belongs to one branch:
 * changing branch empties it, because each branch sells a different menu (BR07).
 * Only ids and quantities are stored; prices are always recalculated on the server (BR13).
 */
public class Cart implements Serializable {

    public static final String SESSION_KEY = "CART";

    private Integer branchId;
    private final List<CartLine> lines = new ArrayList<>();

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public List<CartLine> getLines() {
        return lines;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public int getTotalQuantity() {
        int sum = 0;
        for (CartLine l : lines) {
            sum += l.getQuantity();
        }
        return sum;
    }

    public CartLine find(CartLine.Type type, Integer refId) {
        for (CartLine l : lines) {
            if (l.getType() == type && l.getRefId().equals(refId)) {
                return l;
            }
        }
        return null;
    }

    public void add(CartLine.Type type, Integer refId, int quantity) {
        CartLine existing = find(type, refId);
        if (existing == null) {
            lines.add(new CartLine(type, refId, quantity));
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
        }
    }

    public void update(CartLine.Type type, Integer refId, int quantity) {
        CartLine existing = find(type, refId);
        if (existing == null) {
            return;
        }
        if (quantity <= 0) {
            lines.remove(existing);
        } else {
            existing.setQuantity(quantity);
        }
    }

    public void remove(CartLine.Type type, Integer refId) {
        lines.removeIf(l -> l.getType() == type && l.getRefId().equals(refId));
    }

    public void clear() {
        lines.clear();
        branchId = null;
    }
}
