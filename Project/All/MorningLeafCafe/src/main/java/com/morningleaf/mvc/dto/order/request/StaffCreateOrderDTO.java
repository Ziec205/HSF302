package com.morningleaf.mvc.dto.order.request;

import com.morningleaf.mvc.entity.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Form object for staff creating an order at the counter (for a registered or walk-in customer). */
public class StaffCreateOrderDTO {

    /** REGISTERED (lookup by phone -> customerId) or GUEST (walk-in non-registered customer). */
    @NotNull(message = "Vui lòng chọn khách có tài khoản hoặc khách vãng lai")
    private String customerMode = "REGISTERED";

    /** Selected registered customer account id (required when customerMode = REGISTERED). */
    private Integer customerId;

    @Size(max = 100, message = "Tên khách tối đa 100 ký tự")
    private String guestName;

    @Size(max = 20, message = "Số điện thoại khách tối đa 20 ký tự")
    private String guestPhone;

    @NotNull(message = "Vui lòng chọn ngày nhận")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate pickupDate = LocalDate.now();

    @NotNull(message = "Vui lòng chọn khung giờ nhận")
    private Integer slotId;

    @NotNull(message = "Vui lòng chọn phương thức thanh toán")
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    /** When true, marks the order as paid immediately at the counter (normal orders). */
    private boolean paidNow = true;

    @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
    private String transactionCode;

    @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
    private String voucherCode;

    @Size(max = 400, message = "Ghi chú tối đa 400 ký tự")
    private String note;

    /** Selected quantities keyed by dishId. */
    private Map<Integer, Integer> dishQty = new LinkedHashMap<>();

    /** Selected quantities keyed by comboId. */
    private Map<Integer, Integer> comboQty = new LinkedHashMap<>();

    public boolean isRegisteredMode() {
        return "REGISTERED".equalsIgnoreCase(customerMode);
    }

    public String getCustomerMode() {
        return customerMode;
    }

    public void setCustomerMode(String customerMode) {
        this.customerMode = customerMode;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName == null || guestName.isBlank() ? null : guestName.trim();
    }

    public String getGuestPhone() {
        return guestPhone;
    }

    public void setGuestPhone(String guestPhone) {
        this.guestPhone = guestPhone == null || guestPhone.isBlank() ? null : guestPhone.trim();
    }

    public LocalDate getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(LocalDate pickupDate) {
        this.pickupDate = pickupDate;
    }

    public Integer getSlotId() {
        return slotId;
    }

    public void setSlotId(Integer slotId) {
        this.slotId = slotId;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public boolean isPaidNow() {
        return paidNow;
    }

    public void setPaidNow(boolean paidNow) {
        this.paidNow = paidNow;
    }

    public String getTransactionCode() {
        return transactionCode;
    }

    public void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode == null || transactionCode.isBlank() ? null : transactionCode.trim();
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode == null || voucherCode.isBlank() ? null : voucherCode.trim().toUpperCase();
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note == null || note.isBlank() ? null : note.trim();
    }

    public Map<Integer, Integer> getDishQty() {
        return dishQty;
    }

    public void setDishQty(Map<Integer, Integer> dishQty) {
        this.dishQty = dishQty == null ? new LinkedHashMap<>() : dishQty;
    }

    public Map<Integer, Integer> getComboQty() {
        return comboQty;
    }

    public void setComboQty(Map<Integer, Integer> comboQty) {
        this.comboQty = comboQty == null ? new LinkedHashMap<>() : comboQty;
    }
}
