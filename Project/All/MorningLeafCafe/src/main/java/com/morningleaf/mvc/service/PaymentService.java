package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;

/** Payments of an order: deposit, full, remaining and refund (8.6, BR19-BR26). */
public interface PaymentService {

    /** Customer submits the bank / e-wallet transaction code for the pending payment. */
    void submitTransfer(Account customer, Integer orderId, TransferDTO dto);

    /** Staff checks the transfer and marks the payment SUCCESS (BR22). */
    void confirmPayment(Account user, Integer paymentId);

    void rejectPayment(Account user, Integer paymentId, String reason);

    /** Staff receives money at the counter for what is still owed (FULL or REMAINING). */
    void recordCounterPayment(Account user, Integer orderId, PaymentMethod method, String transactionCode);

    /** Refunds everything paid so far (BR23). */
    void refundAll(Order order, Account by, String reason);

    void cancelPending(Order order);

    /** BR24: derive order payment status from its payments. */
    void recalculate(Order order);

    Payment pendingPayment(Order order);
}
