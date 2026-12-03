package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerVoucherRepository extends JpaRepository<CustomerVoucher, Integer> {

    List<CustomerVoucher> findByCustomerOrderByIssuedAtDesc(Account customer);

    List<CustomerVoucher> findByCustomerAndStatusOrderByExpiresAtAsc(Account customer, CustomerVoucherStatus status);

    List<CustomerVoucher> findByVoucherOrderByIssuedAtDesc(Voucher voucher);

    Optional<CustomerVoucher> findByUsedOrder(Order order);

    /** BR30/BR31: at most one compensation voucher per source order and purpose. */
    boolean existsBySourceOrderAndVoucherPurpose(Order sourceOrder, VoucherPurpose purpose);

    List<CustomerVoucher> findByStatusAndExpiresAtBefore(CustomerVoucherStatus status, LocalDateTime time);
}
