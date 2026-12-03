package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    boolean existsByTransactionCode(String transactionCode);

    List<Payment> findByOrderOrderByCreatedAtAsc(Order order);
}
