package com.morningleaf.mvc.repository.payment;

import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    boolean existsByTransactionCode(String transactionCode);

    List<Payment> findByOrderOrderByCreatedAtAsc(Order order);

    long countByPaymentTypeAndStatus(PaymentType paymentType, PaymentStatus status);
}
