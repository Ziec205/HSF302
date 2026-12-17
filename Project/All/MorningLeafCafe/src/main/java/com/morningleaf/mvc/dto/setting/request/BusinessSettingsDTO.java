package com.morningleaf.mvc.dto.setting.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Admin form: business settings that change how orders are paid and limited. */
public class BusinessSettingsDTO {

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 1, message = "Tối thiểu 1")
    @Max(value = 100, message = "Tối đa 100")
    private Integer fullPrepayMaxItems;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 1, message = "Phải từ 1 đến 100")
    @Max(value = 100, message = "Phải từ 1 đến 100")
    private Integer depositPercent;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 2, message = "Tối thiểu 2")
    @Max(value = 500, message = "Tối đa 500")
    private Integer bulkMinItems;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 0, message = "Không được âm")
    @Max(value = 168, message = "Tối đa 168 giờ (7 ngày)")
    private Integer bulkMinHoursAhead;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 5, message = "Tối thiểu 5 phút")
    @Max(value = 120, message = "Tối đa 120 phút")
    private Integer paymentHoldMinutes;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 1, message = "Tối thiểu 1")
    @Max(value = 20, message = "Tối đa 20")
    private Integer maxActiveOrders;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 0, message = "Không được âm")
    @Max(value = 72, message = "Tối đa 72 giờ")
    private Integer freeCancelHours;

    @NotNull(message = "Bắt buộc nhập")
    @Min(value = 0, message = "Phải từ 0 đến 50")
    @Max(value = 50, message = "Phải từ 0 đến 50")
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
