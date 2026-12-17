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

public interface FinanceService {

    
    void assignReceivingAccount(Payment payment);

    FinanceSummaryView summary(LocalDate from, LocalDate to, Integer branchId);

    
    BigDecimal expectedNet(LocalDate day, Integer accountId);

    
    Reconciliation reconcile(Account admin, LocalDate day, Integer accountId, BigDecimal actualAmount, String note);

    List<Reconciliation> reconciliations(LocalDate from, LocalDate to);

    List<ReceivingAccount> accounts();

    ReceivingAccount getAccount(Integer id);

    ReceivingAccount saveAccount(Account admin, ReceivingAccountDTO dto);

    void toggleAccount(Account admin, Integer id);
}
