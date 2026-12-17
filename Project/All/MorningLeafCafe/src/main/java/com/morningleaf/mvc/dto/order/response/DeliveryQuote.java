package com.morningleaf.mvc.dto.order.response;

import java.math.BigDecimal;

public class DeliveryQuote {

    private Integer branchId;
    private String branchName;
    private BigDecimal distanceKm;
    private BigDecimal radiusKm;
    private BigDecimal fee;
    private boolean inRange;

    public DeliveryQuote() {
    }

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

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(BigDecimal distanceKm) {
        this.distanceKm = distanceKm;
    }

    public BigDecimal getRadiusKm() {
        return radiusKm;
    }

    public void setRadiusKm(BigDecimal radiusKm) {
        this.radiusKm = radiusKm;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    public boolean isInRange() {
        return inRange;
    }

    public void setInRange(boolean inRange) {
        this.inRange = inRange;
    }
}
