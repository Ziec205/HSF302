package com.morningleaf.mvc.entity.payment;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.order.Order;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** has: money in (DEPOSIT/FULL/REMAINING) or out (REFUND) for an order. */
@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Integer paymentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", length = 30, nullable = false)
    private PaymentType paymentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 30, nullable = false)
    private PaymentMethod paymentMethod;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "transaction_code", length = 50)
    private String transactionCode;

    /** Staff/Manager who confirmed the payment or paid the refund. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private Account processedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "note", length = 255)
    private String note;

    /** Account that really received (or paid out, for a refund) this money; set when it succeeds. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiving_account_id")
    private ReceivingAccount receivingAccount;

    /** PayOS orderCode of the current payment link (unique, used by the webhook). */
    @Column(name = "payos_order_code")
    private Long payosOrderCode;

    /** PayOS hosted checkout page. */
    @Column(name = "checkout_url", length = 500)
    private String checkoutUrl;

    /** VietQR content returned by PayOS; the page draws it as a QR image. */
    @Column(name = "qr_code", length = 1000)
    private String qrCode;

    @Column(name = "link_expires_at")
    private LocalDateTime linkExpiresAt;

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public PaymentType getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(PaymentType paymentType) {
        this.paymentType = paymentType;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getTransactionCode() {
        return transactionCode;
    }

    public void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode;
    }

    public Account getProcessedBy() {
        return processedBy;
    }

    public void setProcessedBy(Account processedBy) {
        this.processedBy = processedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getPayosOrderCode() {
        return payosOrderCode;
    }

    public void setPayosOrderCode(Long payosOrderCode) {
        this.payosOrderCode = payosOrderCode;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    public void setCheckoutUrl(String checkoutUrl) {
        this.checkoutUrl = checkoutUrl;
    }

    public String getQrCode() {
        return qrCode;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    public LocalDateTime getLinkExpiresAt() {
        return linkExpiresAt;
    }

    public void setLinkExpiresAt(LocalDateTime linkExpiresAt) {
        this.linkExpiresAt = linkExpiresAt;
    }

    /** True while the PayOS link can still be paid. */
    public boolean hasActiveLink() {
        return checkoutUrl != null && linkExpiresAt != null && linkExpiresAt.isAfter(LocalDateTime.now());
    }

    public void clearLink() {
        this.checkoutUrl = null;
        this.qrCode = null;
        this.linkExpiresAt = null;
    }

    public ReceivingAccount getReceivingAccount() {
        return receivingAccount;
    }

    public void setReceivingAccount(ReceivingAccount receivingAccount) {
        this.receivingAccount = receivingAccount;
    }
}
