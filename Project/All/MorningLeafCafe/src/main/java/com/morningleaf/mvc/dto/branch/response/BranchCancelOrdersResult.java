package com.morningleaf.mvc.dto.branch.response;

/** Summary returned after Admin cancels open orders on a paused branch prior to closure. */
public class BranchCancelOrdersResult {

    private final int cancelledCount;
    private final int remainingDeliveryCount;

    public BranchCancelOrdersResult(int cancelledCount, int remainingDeliveryCount) {
        this.cancelledCount = cancelledCount;
        this.remainingDeliveryCount = remainingDeliveryCount;
    }

    public int getCancelledCount() {
        return cancelledCount;
    }

    public int getRemainingDeliveryCount() {
        return remainingDeliveryCount;
    }
}
