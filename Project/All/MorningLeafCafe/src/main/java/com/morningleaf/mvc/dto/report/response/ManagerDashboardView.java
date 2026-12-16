package com.morningleaf.mvc.dto.report.response;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Branch-scoped snapshot for the Manager dashboard (F7, F-BM06). */
public class ManagerDashboardView {

    private boolean branchAssigned;
    private String branchName;
    private String branchAddress;
    private String branchStatus;

    private long ordersToday;
    private BigDecimal revenueToday = BigDecimal.ZERO;
    private long lateOrdersToday;
    private long pendingBulkOrders;
    private long pendingRefunds;
    private long staffCount;

    private final List<SlotRow> almostFullSlots = new ArrayList<>();

    public boolean isBranchAssigned() {
        return branchAssigned;
    }

    public void setBranchAssigned(boolean branchAssigned) {
        this.branchAssigned = branchAssigned;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getBranchAddress() {
        return branchAddress;
    }

    public void setBranchAddress(String branchAddress) {
        this.branchAddress = branchAddress;
    }

    public String getBranchStatus() {
        return branchStatus;
    }

    public void setBranchStatus(String branchStatus) {
        this.branchStatus = branchStatus;
    }

    public long getOrdersToday() {
        return ordersToday;
    }

    public void setOrdersToday(long ordersToday) {
        this.ordersToday = ordersToday;
    }

    public BigDecimal getRevenueToday() {
        return revenueToday;
    }

    public void setRevenueToday(BigDecimal revenueToday) {
        this.revenueToday = revenueToday;
    }

    public long getLateOrdersToday() {
        return lateOrdersToday;
    }

    public void setLateOrdersToday(long lateOrdersToday) {
        this.lateOrdersToday = lateOrdersToday;
    }

    public long getPendingBulkOrders() {
        return pendingBulkOrders;
    }

    public void setPendingBulkOrders(long pendingBulkOrders) {
        this.pendingBulkOrders = pendingBulkOrders;
    }

    public long getPendingRefunds() {
        return pendingRefunds;
    }

    public void setPendingRefunds(long pendingRefunds) {
        this.pendingRefunds = pendingRefunds;
    }

    public long getStaffCount() {
        return staffCount;
    }

    public void setStaffCount(long staffCount) {
        this.staffCount = staffCount;
    }

    public List<SlotRow> getAlmostFullSlots() {
        return almostFullSlots;
    }

    /** One pickup slot that is full or >= 80% utilized today. */
    public static class SlotRow {
        private final String timeRange;
        private final long usedOrders;
        private final int maxOrders;
        private final long usedItems;
        private final int maxItems;
        private final boolean full;

        public SlotRow(String timeRange, long usedOrders, int maxOrders, long usedItems, int maxItems, boolean full) {
            this.timeRange = timeRange;
            this.usedOrders = usedOrders;
            this.maxOrders = maxOrders;
            this.usedItems = usedItems;
            this.maxItems = maxItems;
            this.full = full;
        }

        public String getTimeRange() {
            return timeRange;
        }

        public long getUsedOrders() {
            return usedOrders;
        }

        public int getMaxOrders() {
            return maxOrders;
        }

        public long getUsedItems() {
            return usedItems;
        }

        public int getMaxItems() {
            return maxItems;
        }

        public boolean isFull() {
            return full;
        }
    }
}
