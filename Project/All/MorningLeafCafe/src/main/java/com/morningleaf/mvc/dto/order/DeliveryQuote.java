package com.morningleaf.mvc.dto.order;

import java.math.BigDecimal;

/** Distance and fee of delivering from one branch to one point (computed on the server). */
public class DeliveryQuote {

    private Integer branchId;
    private String branchName;
    private BigDecimal distanceKm;
    private BigDecimal radiusKm;
    private BigDecimal fee;
    private boolean inRange;

    public DeliveryQuote(Integer branchId, String branchName, BigDecimal distanceKm,
                         BigDecimal radiusKm, BigDecimal fee, boolean inRange) {
        this.branchId = branchId;
        this.branchName = branchName;
        this.distanceKm = distanceKm;
        this.radiusKm = radiusKm;
        this.fee = fee;
        this.inRange = inRange;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public BigDecimal getRadiusKm() {
        return radiusKm;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public boolean isInRange() {
        return inRange;
    }
}
