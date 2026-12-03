package com.morningleaf.mvc.service.payment;

import com.morningleaf.mvc.dto.payment.TransferDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import java.util.List;

/** Payments of an order: deposit, full, remaining and refund (8.6, BR19-BR26, BR31). */
public interface PaymentService {

    /** Customer submits the bank / e-wallet transaction code for the pending payment. */
    void submitTransfer(Account customer, Integer orderId, TransferDTO dto);

    /** Staff checks the transfer and marks the payment SUCCESS (BR22). */
    void confirmPayment(Account user, Integer paymentId);

    void rejectPayment(Account user, Integer paymentId, String reason);

    /** Staff receives money at the counter for what is still owed (FULL or REMAINING). */
    void recordCounterPayment(Account user, Integer orderId, PaymentMethod method, String transactionCode);

    /** BR31: creates a PENDING refund row and sets the order to REFUND_PENDING. */
    void requestRefund(Order order, Account by, java.math.BigDecimal amount, String reason);

    /** Staff/Manager pays the refund back; order becomes REFUNDED. */
    void completeRefund(Account user, Integer paymentId, String transactionCode);

    /** Refunds waiting to be paid back at a branch. */
    List<Payment> findPendingRefunds(Branch branch);

    void cancelPending(Order order);

    /** BR24: derive order payment status from its payments. */
    void recalculate(Order order);

    Payment pendingPayment(Order order);
}
