package com.morningleaf.mvc.dto.payment.response;

import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Read-only view DTO for a payment record belonging to an order (F4). */
public class PaymentViewDTO {

    private final Integer paymentId;
    private final PaymentType paymentType;
    private final String paymentMethod;
    private final PaymentStatus status;
    private final BigDecimal amount;
    private final String transactionCode;
    private final String note;
    private final LocalDateTime createdAt;
    private final LocalDateTime paidAt;

    public PaymentViewDTO(Integer paymentId, PaymentType paymentType, String paymentMethod, PaymentStatus status,
                          BigDecimal amount, String transactionCode, String note,
                          LocalDateTime createdAt, LocalDateTime paidAt) {
        this.paymentId = paymentId;
        this.paymentType = paymentType;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.amount = amount;
        this.transactionCode = transactionCode;
        this.note = note;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
    }

    public static PaymentViewDTO toDto(Payment p) {
        return new PaymentViewDTO(
                p.getPaymentId(),
                p.getPaymentType(),
                p.getPaymentMethod() != null ? p.getPaymentMethod().name() : "",
                p.getStatus(),
                p.getAmount(),
                p.getTransactionCode(),
                p.getNote(),
                p.getCreatedAt(),
                p.getPaidAt());
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public PaymentType getPaymentType() {
        return paymentType;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getTransactionCode() {
        return transactionCode;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public boolean isPendingTransfer() {
        return status == PaymentStatus.PENDING && paymentType != PaymentType.REFUND;
    }
}
