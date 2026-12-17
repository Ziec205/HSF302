package com.morningleaf.mvc.dto.order.response;

import com.morningleaf.mvc.dto.order.request.CartLine;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Cart priced from the database (BR13), ready to show. */
public class CartView {

    /** A priced cart line. */
    public static class Line {
        private final CartLine.Type type;
        private final Integer id;
        private final String name;
        private final String imageUrl;
        private final String detail;
        private final int quantity;
        private final BigDecimal unitPrice;
        private final BigDecimal originalUnitPrice;
        private final boolean available;

        public Line(CartLine.Type type, Integer id, String name, String imageUrl, String detail, int quantity,
                    BigDecimal unitPrice, BigDecimal originalUnitPrice, boolean available) {
            this.type = type;
            this.id = id;
            this.name = name;
            this.imageUrl = imageUrl;
            this.detail = detail;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.originalUnitPrice = originalUnitPrice;
            this.available = available;
        }

        public CartLine.Type getType() {
            return type;
        }

        public Integer getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public String getDetail() {
            return detail;
        }

        public int getQuantity() {
            return quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public BigDecimal getOriginalUnitPrice() {
            return originalUnitPrice;
        }

        public boolean isAvailable() {
            return available;
        }

        public BigDecimal getLineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }

        /** Price before the combo discount (equal to line total for single items). */
        public BigDecimal getOriginalLineTotal() {
            return originalUnitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    private final List<Line> lines = new ArrayList<>();
    private String branchName;
    private Integer branchId;

    public List<Line> getLines() {
        return lines;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public int getTotalQuantity() {
        int sum = 0;
        for (Line l : lines) {
            sum += l.getQuantity();
        }
        return sum;
    }

    /** SubTotal = sum of original prices (before combo savings). */
    public BigDecimal getSubTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Line l : lines) {
            sum = sum.add(l.getOriginalLineTotal());
        }
        return sum;
    }

    /** DiscountAmount = total combo saving (BR15). */
    public BigDecimal getDiscount() {
        return getSubTotal().subtract(getTotal());
    }

    public BigDecimal getTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Line l : lines) {
            sum = sum.add(l.getLineTotal());
        }
        return sum;
    }

    public boolean isHasUnavailable() {
        for (Line l : lines) {
            if (!l.isAvailable()) {
                return true;
            }
        }
        return false;
    }
}
