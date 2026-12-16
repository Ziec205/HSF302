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

    /** P10: every voucher in the customer's wallet (available, used, expired), newest first. */
    List<WalletVoucherDTO> findWalletHistory(Account customer);

    /** Vouchers (personal wallet + active public promos) the customer can see and pick at checkout. */
    List<CheckoutVoucherDTO> findAvailableForCheckout(Account customer, Branch branch, BigDecimal subTotal);

    /** Vouchers for checkout, also evaluating Buy X Get Y cart eligibility. */
    List<CheckoutVoucherDTO> findAvailableForCheckout(Account customer, Branch branch, BigDecimal subTotal, CartView cart);

    /** Validates code for this customer, branch and sub total; throws BusinessException with the reason. */
    Voucher validate(Account customer, String code, Branch branch, BigDecimal subTotal);

    /** Returns true if voucher is not BUY_X_GET_Y or if the cart contains at least buyQuantity of buyDish. */
    boolean isCartEligibleForBuyXGetY(Voucher voucher, CartView cart);

    /** Value of the free gift item(s) for a BUY_X_GET_Y voucher, or ZERO otherwise. */
    BigDecimal giftValueFor(Voucher voucher);

    /** Discount amount, capped by maxDiscount and never above the sub total. */
    BigDecimal discountFor(Voucher voucher, BigDecimal subTotal);

    /** Marks the voucher as used by the order (usedCount / CustomerVoucher USED). */
    void markUsed(Voucher voucher, Account customer, Order order);

    /** Gives the voucher back when the order is cancelled before pickup. */
    void release(Order order);

    /** Scheduled: AVAILABLE personal vouchers past expiresAt become EXPIRED. */
    int expireVouchers();
}
