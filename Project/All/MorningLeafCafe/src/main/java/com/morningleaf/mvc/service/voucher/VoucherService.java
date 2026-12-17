package com.morningleaf.mvc.service.voucher;

import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.dto.voucher.response.CheckoutVoucherDTO;
import com.morningleaf.mvc.dto.voucher.request.IssueVoucherDTO;
import com.morningleaf.mvc.dto.voucher.request.VoucherDTO;
import com.morningleaf.mvc.dto.voucher.response.WalletVoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.voucher.CustomerVoucher;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import java.math.BigDecimal;
import java.util.List;

public interface VoucherService {

    List<Voucher> findAll();

    Voucher getById(Integer id);

    Voucher save(Account admin, VoucherDTO dto);

    void toggleActive(Integer voucherId);

    VoucherDTO toDto(Voucher voucher);

    
    List<CustomerVoucher> issue(Account admin, IssueVoucherDTO dto);

    
    CustomerVoucher issueAutomatic(Account customer, VoucherPurpose purpose, Order sourceOrder, String note);

    
    List<CustomerVoucher> findWallet(Account customer);

    
    List<WalletVoucherDTO> findWalletHistory(Account customer);

    
    List<CheckoutVoucherDTO> findAvailableForCheckout(Account customer, Branch branch, BigDecimal subTotal);

    
    List<CheckoutVoucherDTO> findAvailableForCheckout(Account customer, Branch branch, BigDecimal subTotal, CartView cart);

    
    Voucher validate(Account customer, String code, Branch branch, BigDecimal subTotal);

    
    boolean isCartEligibleForBuyXGetY(Voucher voucher, CartView cart);

    
    BigDecimal giftValueFor(Voucher voucher);

    
    BigDecimal discountFor(Voucher voucher, BigDecimal subTotal);

    
    void markUsed(Voucher voucher, Account customer, Order order);

    
    void release(Order order);

    
    int expireVouchers();
}
