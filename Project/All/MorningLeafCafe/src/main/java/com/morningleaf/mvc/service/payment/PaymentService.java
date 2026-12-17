package com.morningleaf.mvc.service.payment;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;

public interface PaymentService {

    
    List<Payment> findAllPendingRefunds();

    
    void assignReceivingAccount(Payment payment);

    
    Order getOrderForPayment(Account customer, Integer orderId);

    
    Payment pendingPayment(Order order);

    
    Payment preparePayOSLink(Account customer, Integer orderId);

    
    boolean syncWithPayOS(Integer orderId);

    
    void handlePayOSWebhook(Object webhookBody);

    
    void cancelPayOSLink(Account customer, Integer orderId);

    
    void confirmPayment(Account user, Integer paymentId);

    void rejectPayment(Account user, Integer paymentId, String reason);

    
    void recordCounterPayment(Account user, Integer orderId, PaymentMethod method, String transactionCode);

    
    void requestRefund(Order order, Account by, BigDecimal amount, String reason);

    
    void completeRefund(Account user, Integer paymentId, String transactionCode);

    
    List<Payment> findPendingRefunds(Branch branch);

    
    void cancelPending(Order order);

    
    void recalculate(Order order);
}
