package com.morningleaf.mvc.dto.inventory.request;

import java.math.BigDecimal;

/** One direct conversion rule inside a Unit form: 1 [this unit] = factor * [target unit]. */
public class UnitConversionLineDTO {

    private Integer targetUnitId;
    private BigDecimal factor;

    public Integer getTargetUnitId() {
        return targetUnitId;
    }

    public void setTargetUnitId(Integer targetUnitId) {
        this.targetUnitId = targetUnitId;
    }

    public BigDecimal getFactor() {
        return factor;
    }

    public void setFactor(BigDecimal factor) {
        this.factor = factor;
    }
}
