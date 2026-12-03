package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VoucherRepository extends JpaRepository<Voucher, Integer> {

    List<Voucher> findAllByOrderByCreatedAtDesc();

    Optional<Voucher> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndVoucherIdNot(String code, Integer voucherId);

    /** Admin-defined template the system uses for automatic vouchers (pre-order, late, cancel). */
    Optional<Voucher> findFirstByPurposeAndActiveTrueOrderByCreatedAtDesc(VoucherPurpose purpose);

    @Query("select count(o) from Order o where o.voucher = :voucher and o.customer = :customer "
            + "and o.status not in (com.morningleaf.mvc.entity.OrderStatus.CANCELLED, com.morningleaf.mvc.entity.OrderStatus.REJECTED, "
            + "com.morningleaf.mvc.entity.OrderStatus.EXPIRED)")
    long countUsesByCustomer(@Param("voucher") Voucher voucher, @Param("customer") Account customer);
}
