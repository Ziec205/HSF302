package com.morningleaf.mvc.dto.payment.response;

import com.morningleaf.mvc.entity.payment.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Read-only view DTO for Staff pending refund rows (F4, BR31). */
public class RefundViewDTO {

    private Integer paymentId;
    private Integer orderId;
    private String orderCode;
    private String customerName;
    private String customerPhone;
    private BigDecimal amount;
    private String paymentMethod;
    private String note;
    private LocalDateTime createdAt;

    public static RefundViewDTO toDto(Payment p) {
        RefundViewDTO dto = new RefundViewDTO();
        if (p == null) {
            return dto;
        }
        dto.setPaymentId(p.getPaymentId());
        if (p.getOrder() != null) {
            dto.setOrderId(p.getOrder().getOrderId());
            dto.setOrderCode(p.getOrder().getCode());
            if (p.getOrder().getCustomer() != null) {
                dto.setCustomerName(p.getOrder().getDisplayCustomerName());
                dto.setCustomerPhone(p.getOrder().getDisplayCustomerPhone());
            }
        }
        dto.setAmount(p.getAmount());
        dto.setPaymentMethod(p.getPaymentMethod() != null ? p.getPaymentMethod().name() : "");
        dto.setNote(p.getNote());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
