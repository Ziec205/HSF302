package com.morningleaf.mvc.service.impl.finance;

import com.morningleaf.mvc.dto.finance.response.FinanceSummaryView;
import com.morningleaf.mvc.dto.finance.request.ReceivingAccountDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.finance.ReceivingAccountType;
import com.morningleaf.mvc.entity.finance.Reconciliation;
import com.morningleaf.mvc.entity.finance.ReconciliationStatus;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.finance.ReceivingAccountRepository;
import com.morningleaf.mvc.repository.finance.ReconciliationRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.payment.PaymentRepository;
import com.morningleaf.mvc.service.finance.FinanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class FinanceServiceImpl implements FinanceService {

    /** Closed orders whose remaining paid money (after refunds) is kept by the shop. */
    private static final Set<OrderStatus> CLOSED_UNFINISHED = EnumSet.of(
            OrderStatus.CANCELLED, OrderStatus.REJECTED, OrderStatus.NO_SHOW, OrderStatus.EXPIRED,
            OrderStatus.DELIVERY_FAILED);

    private final ReceivingAccountRepository accountRepository;
    private final ReconciliationRepository reconciliationRepository;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;

    public FinanceServiceImpl(ReceivingAccountRepository accountRepository, ReconciliationRepository reconciliationRepository,
                              PaymentRepository paymentRepository, OrderRepository orderRepository,
                              BranchRepository branchRepository) {
        this.accountRepository = accountRepository;
        this.reconciliationRepository = reconciliationRepository;
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
    }

    // ------------------------------------------------------------------ which account received the money

    @Override
    @Transactional
    public void assignReceivingAccount(Payment payment) {
        if (payment == null || payment.getReceivingAccount() != null) {
            return;
        }
        boolean cash = payment.getPaymentMethod() == PaymentMethod.CASH || "CASH".equals(payment.getTransactionCode());
        Branch branch = payment.getOrder() != null ? payment.getOrder().getBranch() : null;
        ReceivingAccount account = null;
        if (cash && branch != null) {
            account = accountRepository.findFirstByAccountTypeAndBranch(ReceivingAccountType.CASH, branch)
                    .orElseGet(() -> createDrawer(branch));
        }
        if (account == null) {
            account = accountRepository.findFirstByAccountTypeAndActiveTrueOrderByAccountIdAsc(ReceivingAccountType.BANK)
                    .orElse(null);
        }
        payment.setReceivingAccount(account);
    }

    /** A branch opened after V16 gets its cash drawer the first time it takes cash. */
    private ReceivingAccount createDrawer(Branch branch) {
        ReceivingAccount drawer = new ReceivingAccount();
        drawer.setAccountType(ReceivingAccountType.CASH);
        drawer.setAccountName("Cash drawer – " + branch.getBranchName());
        drawer.setBranch(branch);
        return accountRepository.save(drawer);
    }

    // ------------------------------------------------------------------ summary

    @Override
    public FinanceSummaryView summary(LocalDate from, LocalDate to, Integer branchId) {
        FinanceSummaryView view = new FinanceSummaryView();
        view.setFrom(from);
        view.setTo(to);
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        Map<Integer, FinanceSummaryView.AccountRow> rows = new LinkedHashMap<>();
        for (ReceivingAccount a : accountRepository.findAllByOrderByAccountTypeAscAccountNameAsc()) {
            if (branchId == null || a.getBranch() == null || Objects.equals(a.getBranch().getBranchId(), branchId)) {
                rows.put(a.getAccountId(), new FinanceSummaryView.AccountRow(a));
            }
        }

        BigDecimal in = BigDecimal.ZERO;
        BigDecimal out = BigDecimal.ZERO;
        int unassigned = 0;
        for (Payment p : paymentRepository.findSettledBetween(start, end)) {
            if (branchId != null && !Objects.equals(p.getOrder().getBranch().getBranchId(), branchId)) {
                continue;
            }
            view.getLedger().add(p);
            boolean refund = p.getPaymentType() == PaymentType.REFUND;
            if (refund) {
                out = out.add(p.getAmount());
            } else {
                in = in.add(p.getAmount());
            }
            FinanceSummaryView.AccountRow row = p.getReceivingAccount() == null ? null
                    : rows.get(p.getReceivingAccount().getAccountId());
            if (row == null) {
                unassigned++;
            } else if (refund) {
                row.addRefund(p.getAmount());
            } else {
                row.addIn(p.getAmount());
            }
        }
        view.getAccounts().addAll(rows.values());
        view.setTotalIn(in);
        view.setTotalRefunds(out);
        view.setUnassigned(unassigned);

        // Revenue is recognized when the order is completed.
        BigDecimal revenue = BigDecimal.ZERO;
        int completed = 0;
        for (Order o : orderRepository.findCompletedBetween(start, end)) {
            if (branchId == null || Objects.equals(o.getBranch().getBranchId(), branchId)) {
                revenue = revenue.add(o.getTotalAmount());
                completed++;
            }
        }
        view.setRecognizedRevenue(revenue);
        view.setCompletedOrders(completed);

        // Deposits kept after a late cancel / no-show (closed in the period), and money paid for orders still open.
        BigDecimal kept = BigDecimal.ZERO;
        BigDecimal advances = BigDecimal.ZERO;
        for (Order o : orderRepository.findAllByOrderByOrderDateDesc()) {
            if (branchId != null && !Objects.equals(o.getBranch().getBranchId(), branchId)) {
                continue;
            }
            // Money waiting to be refunded is neither income nor an advance any more.
            BigDecimal paid = o.getPaidAmount().subtract(pendingRefund(o));
            if (paid.signum() <= 0) {
                continue;
            }
            if (o.getStatus().isActive()) {
                advances = advances.add(paid);
            } else if (CLOSED_UNFINISHED.contains(o.getStatus())) {
                LocalDateTime closedAt = o.getCancelledAt() != null ? o.getCancelledAt() : o.getPromisedAt();
                if (closedAt != null && !closedAt.isBefore(start) && closedAt.isBefore(end)) {
                    kept = kept.add(paid);
                }
            }
        }
        view.setKeptDeposits(kept);
        view.setCustomerAdvances(advances);
        return view;
    }

    private static BigDecimal pendingRefund(Order order) {
        return order.getPayments().stream()
                .filter(p -> p.getPaymentType() == PaymentType.REFUND && p.getStatus() == PaymentStatus.PENDING)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ reconciliation

    @Override
    public BigDecimal expectedNet(LocalDate day, Integer accountId) {
        BigDecimal net = BigDecimal.ZERO;
        for (Payment p : paymentRepository.findSettledBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay())) {
            if (p.getReceivingAccount() != null && Objects.equals(p.getReceivingAccount().getAccountId(), accountId)) {
                net = p.getPaymentType() == PaymentType.REFUND ? net.subtract(p.getAmount()) : net.add(p.getAmount());
            }
        }
        return net;
    }

    @Override
    @Transactional
    public Reconciliation reconcile(Account admin, LocalDate day, Integer accountId, BigDecimal actualAmount, String note) {
        requireAdmin(admin);
        if (day == null || accountId == null || actualAmount == null) {
            throw new BusinessException("Please choose a day and an account and enter the real amount");
        }
        if (day.isAfter(LocalDate.now())) {
            throw new BusinessException("You cannot reconcile a day in the future");
        }
        ReceivingAccount account = getAccount(accountId);
        BigDecimal expected = expectedNet(day, accountId);
        BigDecimal difference = actualAmount.subtract(expected);
        Reconciliation r = reconciliationRepository.findByReconDateAndAccount(day, account).orElseGet(Reconciliation::new);
        r.setReconDate(day);
        r.setAccount(account);
        r.setExpectedAmount(expected);
        r.setActualAmount(actualAmount);
        r.setDifference(difference);
        r.setStatus(difference.signum() == 0 ? ReconciliationStatus.MATCHED : ReconciliationStatus.MISMATCH);
        r.setNote(note == null || note.isBlank() ? null : (note.length() > 500 ? note.substring(0, 500) : note.trim()));
        r.setReconciledBy(admin);
        r.setReconciledAt(LocalDateTime.now());
        return reconciliationRepository.save(r);
    }

    @Override
    public List<Reconciliation> reconciliations(LocalDate from, LocalDate to) {
        return reconciliationRepository.findByReconDateBetweenOrderByReconDateDescAccountAccountNameAsc(from, to);
    }

    // ------------------------------------------------------------------ accounts

    @Override
    public List<ReceivingAccount> accounts() {
        return accountRepository.findAllByOrderByAccountTypeAscAccountNameAsc();
    }

    @Override
    public ReceivingAccount getAccount(Integer id) {
        return accountRepository.findById(id).orElseThrow(() -> new NotFoundException("Receiving account not found"));
    }

    @Override
    @Transactional
    public ReceivingAccount saveAccount(Account admin, ReceivingAccountDTO dto) {
        requireAdmin(admin);
        ReceivingAccount a = dto.getAccountId() == null ? new ReceivingAccount() : getAccount(dto.getAccountId());
        if (dto.getAccountId() != null && a.getAccountType() != dto.getAccountType()) {
            throw new BusinessException("The type of an existing account cannot be changed");
        }
        Branch branch = null;
        if (dto.getAccountType() == ReceivingAccountType.CASH) {
            if (dto.getBranchId() == null) {
                throw new BusinessException("A cash drawer must belong to a branch");
            }
            branch = branchRepository.findById(dto.getBranchId()).orElseThrow(() -> new NotFoundException("Branch not found"));
            ReceivingAccount existing = accountRepository.findFirstByAccountTypeAndBranch(ReceivingAccountType.CASH, branch).orElse(null);
            if (existing != null && !Objects.equals(existing.getAccountId(), a.getAccountId())) {
                throw new BusinessException(branch.getBranchName() + " already has a cash drawer");
            }
        } else if (dto.getAccountNumber() == null || dto.getAccountNumber().isBlank() || dto.getBankName() == null) {
            throw new BusinessException("A bank account needs the bank name and the account number");
        }
        a.setAccountType(dto.getAccountType());
        a.setAccountName(dto.getAccountName());
        a.setBranch(branch);
        boolean bank = dto.getAccountType() == ReceivingAccountType.BANK;
        a.setBankName(bank ? dto.getBankName() : null);
        a.setAccountNumber(bank ? dto.getAccountNumber() : null);
        a.setAccountHolder(bank ? dto.getAccountHolder() : null);
        return accountRepository.save(a);
    }

    @Override
    @Transactional
    public void toggleAccount(Account admin, Integer id) {
        requireAdmin(admin);
        ReceivingAccount a = getAccount(id);
        if (a.isActive() && a.getAccountType() == ReceivingAccountType.BANK
                && accountRepository.findAll().stream().noneMatch(x -> x.isActive() && x.getAccountType() == ReceivingAccountType.BANK
                && !Objects.equals(x.getAccountId(), id))) {
            throw new BusinessException("Keep at least one active bank account: QR payments must land somewhere");
        }
        a.setActive(!a.isActive());
    }

    private void requireAdmin(Account admin) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only an Admin can manage finance");
        }
    }
}
