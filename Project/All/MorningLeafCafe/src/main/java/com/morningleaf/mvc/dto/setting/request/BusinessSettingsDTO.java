package com.morningleaf.mvc.dto.setting.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Admin form: business settings that change how orders are paid and limited. */
public class BusinessSettingsDTO {

    @NotNull(message = "Required")
    @Min(value = 1, message = "Must be at least 1")
    @Max(value = 100, message = "Must be at most 100")
    private Integer fullPrepayMaxItems;

    @NotNull(message = "Required")
    @Min(value = 1, message = "Must be between 1 and 100")
    @Max(value = 100, message = "Must be between 1 and 100")
    private Integer depositPercent;

    @NotNull(message = "Required")
    @Min(value = 2, message = "Must be at least 2")
    @Max(value = 500, message = "Must be at most 500")
    private Integer bulkMinItems;

    @NotNull(message = "Required")
    @Min(value = 0, message = "Must not be negative")
    @Max(value = 168, message = "Must be at most 168 hours (7 days)")
    private Integer bulkMinHoursAhead;

    @NotNull(message = "Required")
    @Min(value = 5, message = "Must be at least 5 minutes")
    @Max(value = 120, message = "Must be at most 120 minutes")
    private Integer paymentHoldMinutes;

    @NotNull(message = "Required")
    @Min(value = 1, message = "Must be at least 1")
    @Max(value = 20, message = "Must be at most 20")
    private Integer maxActiveOrders;

    @NotNull(message = "Required")
    @Min(value = 0, message = "Must not be negative")
    @Max(value = 72, message = "Must be at most 72 hours")
    private Integer freeCancelHours;

    @NotNull(message = "Required")
    @Min(value = 0, message = "Must be between 0 and 50")
    @Max(value = 50, message = "Must be between 0 and 50")
    private Integer preOrderDiscountPercent;

    public Integer getFullPrepayMaxItems() { return fullPrepayMaxItems; }
    public void setFullPrepayMaxItems(Integer v) { this.fullPrepayMaxItems = v; }
    public Integer getDepositPercent() { return depositPercent; }
    public void setDepositPercent(Integer v) { this.depositPercent = v; }
    public Integer getBulkMinItems() { return bulkMinItems; }
    public void setBulkMinItems(Integer v) { this.bulkMinItems = v; }
    public Integer getBulkMinHoursAhead() { return bulkMinHoursAhead; }
    public void setBulkMinHoursAhead(Integer v) { this.bulkMinHoursAhead = v; }
    public Integer getPaymentHoldMinutes() { return paymentHoldMinutes; }
    public void setPaymentHoldMinutes(Integer v) { this.paymentHoldMinutes = v; }
    public Integer getMaxActiveOrders() { return maxActiveOrders; }
    public void setMaxActiveOrders(Integer v) { this.maxActiveOrders = v; }
    public Integer getFreeCancelHours() { return freeCancelHours; }
    public void setFreeCancelHours(Integer v) { this.freeCancelHours = v; }
    public Integer getPreOrderDiscountPercent() { return preOrderDiscountPercent; }
    public void setPreOrderDiscountPercent(Integer v) { this.preOrderDiscountPercent = v; }
}
