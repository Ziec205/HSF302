package com.morningleaf.mvc.dto.report.response;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Numbers shown on the Admin dashboard (V12). */
public class AdminDashboardView {

    /** One row of the "Branches today" table. */
    public static class BranchRow {
        private final String branchName;
        private final String status;
        private final long orders;
        private final BigDecimal revenue;

        public BranchRow(String branchName, String status, long orders, BigDecimal revenue) {
            this.branchName = branchName;
            this.status = status;
            this.orders = orders;
            this.revenue = revenue;
        }

        public String getBranchName() {
            return branchName;
        }

        public String getStatus() {
            return status;
        }

        public long getOrders() {
            return orders;
        }

        public BigDecimal getRevenue() {
            return revenue;
        }
    }

    private long openBranches;
    private long temporarilyClosedBranches;
    private long closedBranches;
    private long ordersToday;
    private BigDecimal revenueToday = BigDecimal.ZERO;
    private long refundsPending;
    private long flaggedCustomers;
    private long vouchersAlmostUsedUp;
    private final List<BranchRow> branches = new ArrayList<>();

    public long getOpenBranches() {
        return openBranches;
    }

    public void setOpenBranches(long openBranches) {
        this.openBranches = openBranches;
    }

    public long getTemporarilyClosedBranches() {
        return temporarilyClosedBranches;
    }

    public void setTemporarilyClosedBranches(long temporarilyClosedBranches) {
        this.temporarilyClosedBranches = temporarilyClosedBranches;
    }

    public long getClosedBranches() {
        return closedBranches;
    }

    public void setClosedBranches(long closedBranches) {
        this.closedBranches = closedBranches;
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

    public long getRefundsPending() {
        return refundsPending;
    }

    public void setRefundsPending(long refundsPending) {
        this.refundsPending = refundsPending;
    }

    public long getFlaggedCustomers() {
        return flaggedCustomers;
    }

    public void setFlaggedCustomers(long flaggedCustomers) {
        this.flaggedCustomers = flaggedCustomers;
    }

    public long getVouchersAlmostUsedUp() {
        return vouchersAlmostUsedUp;
    }

    public void setVouchersAlmostUsedUp(long vouchersAlmostUsedUp) {
        this.vouchersAlmostUsedUp = vouchersAlmostUsedUp;
    }

    public List<BranchRow> getBranches() {
        return branches;
    }
}
