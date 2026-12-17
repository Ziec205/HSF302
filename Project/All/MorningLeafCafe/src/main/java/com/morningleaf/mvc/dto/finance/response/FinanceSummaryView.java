package com.morningleaf.mvc.dto.finance.response;

import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.payment.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Finance page: money per receiving account, recognized revenue and the payment ledger for a period. */
public class FinanceSummaryView {

    /** Money that really moved through one account in the period. */
    public static class AccountRow {
        private final ReceivingAccount account;
        private BigDecimal moneyIn = BigDecimal.ZERO;
        private BigDecimal refunds = BigDecimal.ZERO;
        private int transactions;

        public AccountRow(ReceivingAccount account) {
            this.account = account;
        }

        public void addIn(BigDecimal amount) { moneyIn = moneyIn.add(amount); transactions++; }
        public void addRefund(BigDecimal amount) { refunds = refunds.add(amount); transactions++; }
        public ReceivingAccount getAccount() { return account; }
        public BigDecimal getMoneyIn() { return moneyIn; }
        public BigDecimal getRefunds() { return refunds; }
        public BigDecimal getNet() { return moneyIn.subtract(refunds); }
        public int getTransactions() { return transactions; }
    }

    private LocalDate from;
    private LocalDate to;
    private final List<AccountRow> accounts = new ArrayList<>();
    private final List<Payment> ledger = new ArrayList<>();
    private BigDecimal totalIn = BigDecimal.ZERO;
    private BigDecimal totalRefunds = BigDecimal.ZERO;
    private BigDecimal recognizedRevenue = BigDecimal.ZERO;
    private int completedOrders;
    private BigDecimal keptDeposits = BigDecimal.ZERO;
    private BigDecimal customerAdvances = BigDecimal.ZERO;
    private int unassigned;

    public LocalDate getFrom() { return from; }
    public void setFrom(LocalDate from) { this.from = from; }
    public LocalDate getTo() { return to; }
    public void setTo(LocalDate to) { this.to = to; }
    public List<AccountRow> getAccounts() { return accounts; }
    public List<Payment> getLedger() { return ledger; }
    public BigDecimal getTotalIn() { return totalIn; }
    public void setTotalIn(BigDecimal totalIn) { this.totalIn = totalIn; }
    public BigDecimal getTotalRefunds() { return totalRefunds; }
    public void setTotalRefunds(BigDecimal totalRefunds) { this.totalRefunds = totalRefunds; }
    public BigDecimal getNetReceived() { return totalIn.subtract(totalRefunds); }
    public BigDecimal getRecognizedRevenue() { return recognizedRevenue; }
    public void setRecognizedRevenue(BigDecimal recognizedRevenue) { this.recognizedRevenue = recognizedRevenue; }
    public int getCompletedOrders() { return completedOrders; }
    public void setCompletedOrders(int completedOrders) { this.completedOrders = completedOrders; }
    public BigDecimal getKeptDeposits() { return keptDeposits; }
    public void setKeptDeposits(BigDecimal keptDeposits) { this.keptDeposits = keptDeposits; }
    public BigDecimal getCustomerAdvances() { return customerAdvances; }
    public void setCustomerAdvances(BigDecimal customerAdvances) { this.customerAdvances = customerAdvances; }
    public int getUnassigned() { return unassigned; }
    public void setUnassigned(int unassigned) { this.unassigned = unassigned; }
}
