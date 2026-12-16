package com.morningleaf.mvc.service.finance;

import com.morningleaf.mvc.dto.finance.response.FinanceSummaryView;
import com.morningleaf.mvc.dto.finance.request.ReceivingAccountDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.finance.Reconciliation;
import com.morningleaf.mvc.entity.payment.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Finance (lecturer feedback 5): which account really received each payment, recognized revenue,
 * and daily reconciliation of every account against the bank statement or the counted cash.
 *
 * Money flow: customer pays by QR → PayOS → chain bank account; customer pays cash at the counter →
 * that branch's cash drawer. Refunds leave from the account they are paid from (cash refund → drawer,
 * transfer refund → bank). Revenue is recognized when an order is COMPLETED; money paid for orders
 * not finished yet is a customer advance; a deposit the shop keeps after a late cancel or no-show is
 * also income.
 */
public interface FinanceService {

    /** Sets the receiving account of a payment that has just succeeded (no-op if already set). */
    void assignReceivingAccount(Payment payment);

    FinanceSummaryView summary(LocalDate from, LocalDate to, Integer branchId);

    /** Net money (in minus refunds) the system recorded for one account on one day. */
    BigDecimal expectedNet(LocalDate day, Integer accountId);

    /** Admin records the real amount for one account and day; re-reconciling a day replaces it. */
    Reconciliation reconcile(Account admin, LocalDate day, Integer accountId, BigDecimal actualAmount, String note);

    List<Reconciliation> reconciliations(LocalDate from, LocalDate to);

    List<ReceivingAccount> accounts();

    ReceivingAccount getAccount(Integer id);

    ReceivingAccount saveAccount(Account admin, ReceivingAccountDTO dto);

    void toggleAccount(Account admin, Integer id);
}
