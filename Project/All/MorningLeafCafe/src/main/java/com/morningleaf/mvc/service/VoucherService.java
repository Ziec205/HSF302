package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.math.BigDecimal;
import java.util.List;

/** Vouchers managed by Admin: PUBLIC codes and PERSONAL vouchers per customer (BR29-BR31, BR33). */
public interface VoucherService {

    List<Voucher> findAll();

    Voucher getById(Integer id);

    Voucher save(Account admin, VoucherDTO dto);

    void toggleActive(Integer voucherId);

    VoucherDTO toDto(Voucher voucher);

    /** Admin gives a PERSONAL voucher to chosen customers. */
    List<CustomerVoucher> issue(Account admin, IssueVoucherDTO dto);

    /** System issues the Admin-defined template of the given purpose (pre-order, late, cancel). Returns null if no active template. */
    CustomerVoucher issueAutomatic(Account customer, VoucherPurpose purpose, Order sourceOrder, String note);

    /** Vouchers the customer can still use. */
    List<CustomerVoucher> findWallet(Account customer);

    /** Validates code for this customer, branch and sub total; throws BusinessException with the reason. */
    Voucher validate(Account customer, String code, Branch branch, BigDecimal subTotal);

    /** Discount amount, capped by maxDiscount and never above the sub total. */
    BigDecimal discountFor(Voucher voucher, BigDecimal subTotal);

    /** Marks the voucher as used by the order (usedCount / CustomerVoucher USED). */
    void markUsed(Voucher voucher, Account customer, Order order);

    /** Gives the voucher back when the order is cancelled before pickup. */
    void release(Order order);

    /** Scheduled: AVAILABLE personal vouchers past expiresAt become EXPIRED. */
    int expireVouchers();
}
