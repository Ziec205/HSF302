package com.morningleaf.mvc.service.payment;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;

/**
 * Payments of an order: deposit, full, remaining and refund (8.6, BR19-BR26, BR31).
 * Online payments go through PayOS (VietQR); cash is recorded by staff at the counter.
 */
public interface PaymentService {

    /** Admin: refunds waiting in every branch. A closed branch has no staff left to pay them. */
    List<Payment> findAllPendingRefunds();

    /** Finance: records which account (bank / branch cash drawer) received a payment that just succeeded. */
    void assignReceivingAccount(Payment payment);


    /** Customer's order with its payments loaded (for the QR Payment page). Throws NotFound for other customers' orders. */
    Order getOrderForPayment(Account customer, Integer orderId);

    /** The pending DEPOSIT / FULL / REMAINING payment of the order, or null when nothing is owed online. */
    Payment pendingPayment(Order order);

    /**
     * V14: returns the pending online payment with a live PayOS link (checkout URL + QR).
     * Reuses the current link while it is valid, otherwise creates a new one.
     */
    Payment preparePayOSLink(Account customer, Integer orderId);

    /**
     * Asks PayOS for the link status and marks the payment SUCCESS when PayOS says PAID.
     * Used by the return URL and by the page polling. Returns true when the order has nothing left to pay online.
     */
    boolean syncWithPayOS(Integer orderId);

    /** PayOS webhook: verifies the signature, then marks the matching payment as paid. */
    void handlePayOSWebhook(Object webhookBody);

    /** Customer leaves PayOS checkout: the link is cancelled, the payment stays PENDING until the deadline. */
    void cancelPayOSLink(Account customer, Integer orderId);

    /** Staff checks a pending payment and marks it SUCCESS (e.g. a bank transfer seen in the bank app) (BR22). */
    void confirmPayment(Account user, Integer paymentId);

    void rejectPayment(Account user, Integer paymentId, String reason);

    /** Staff receives money at the counter for what is still owed (FULL or REMAINING). */
    void recordCounterPayment(Account user, Integer orderId, PaymentMethod method, String transactionCode);

    /** BR31: creates a PENDING refund row and sets the order to REFUND_PENDING. */
    void requestRefund(Order order, Account by, BigDecimal amount, String reason);

    /** Staff/Manager pays the refund back; order becomes REFUNDED. */
    void completeRefund(Account user, Integer paymentId, String transactionCode);

    /** Refunds waiting to be paid back at a branch. */
    List<Payment> findPendingRefunds(Branch branch);

    /** Cancels pending money-in payments (and their PayOS links) when an order is cancelled or expires. */
    void cancelPending(Order order);

    /** BR24: derive order payment status from its payments. */
    void recalculate(Order order);
}
