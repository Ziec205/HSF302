package com.morningleaf.mvc.repository.payment;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    boolean existsByTransactionCode(String transactionCode);

    List<Payment> findByOrderOrderByCreatedAtAsc(Order order);

    long countByPaymentTypeAndStatus(PaymentType paymentType, PaymentStatus status);

    Optional<Payment> findByPayosOrderCode(Long payosOrderCode);

    /** Pending money-in row of an order (DEPOSIT / FULL / REMAINING), newest first. */
    @Query("select p from Payment p where p.order = :order and p.status = com.morningleaf.mvc.entity.payment.PaymentStatus.PENDING "
            + "and p.paymentType <> com.morningleaf.mvc.entity.payment.PaymentType.REFUND order by p.createdAt desc")
    List<Payment> findPendingIncoming(@Param("order") Order order);

    /** Refunds of a branch waiting to be paid back (BR31). */
    @Query("select p from Payment p join fetch p.order o join fetch o.customer where o.branch = :branch "
            + "and p.paymentType = com.morningleaf.mvc.entity.payment.PaymentType.REFUND "
            + "and p.status = com.morningleaf.mvc.entity.payment.PaymentStatus.PENDING order by p.createdAt asc")
    List<Payment> findPendingRefunds(@Param("branch") Branch branch);

    /** Finance: refunds still owed to customers in every branch, closed ones included; oldest first. */
    @Query("select p from Payment p join fetch p.order o join fetch o.branch join fetch o.customer "
            + "where p.paymentType = com.morningleaf.mvc.entity.payment.PaymentType.REFUND "
            + "and p.status = com.morningleaf.mvc.entity.payment.PaymentStatus.PENDING order by p.createdAt asc")
    List<Payment> findAllPendingRefunds();

    /** Finance: money that really moved (incoming and refunds) in [from, to), with order, branch and account. */
    @Query("select p from Payment p join fetch p.order o join fetch o.branch left join fetch p.receivingAccount "
            + "where p.status = com.morningleaf.mvc.entity.payment.PaymentStatus.SUCCESS "
            + "and p.paidAt >= :from and p.paidAt < :to order by p.paidAt desc")
    List<Payment> findSettledBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
