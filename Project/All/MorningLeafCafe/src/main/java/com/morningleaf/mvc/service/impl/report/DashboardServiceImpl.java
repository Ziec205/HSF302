package com.morningleaf.mvc.service.impl.report;

import com.morningleaf.mvc.dto.report.AdminDashboardView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.payment.PaymentRepository;
import com.morningleaf.mvc.repository.voucher.VoucherRepository;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.report.DashboardService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final BranchRepository branchRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final VoucherRepository voucherRepository;
    private final AccountService accountService;

    public DashboardServiceImpl(BranchRepository branchRepository, OrderRepository orderRepository,
                                PaymentRepository paymentRepository, VoucherRepository voucherRepository,
                                AccountService accountService) {
        this.branchRepository = branchRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.voucherRepository = voucherRepository;
        this.accountService = accountService;
    }

    @Override
    public AdminDashboardView buildAdminDashboard(LocalDate day) {
        AdminDashboardView v = new AdminDashboardView();
        v.setOpenBranches(branchRepository.countByStatus(BranchStatus.OPEN));
        v.setTemporarilyClosedBranches(branchRepository.countByStatus(BranchStatus.TEMPORARILY_CLOSED));
        v.setClosedBranches(branchRepository.countByStatus(BranchStatus.CLOSED));
        v.setRefundsPending(paymentRepository.countByPaymentTypeAndStatus(PaymentType.REFUND, PaymentStatus.PENDING));
        v.setFlaggedCustomers(accountService.findFlaggedCustomers().size());
        v.setVouchersAlmostUsedUp(voucherRepository.countAlmostUsedUp());

        Map<Integer, Object[]> today = new HashMap<>();
        for (Object[] row : orderRepository.summaryByBranch(day)) {
            today.put((Integer) row[0], row);
        }
        long orders = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        for (Branch b : branchRepository.findAllByOrderByBranchNameAsc()) {
            Object[] row = today.get(b.getBranchId());
            long count = row == null ? 0 : ((Number) row[1]).longValue();
            BigDecimal money = row == null ? BigDecimal.ZERO : new BigDecimal(row[2].toString());
            orders += count;
            revenue = revenue.add(money);
            v.getBranches().add(new AdminDashboardView.BranchRow(b.getBranchName(), b.getStatus().name(), count, money));
        }
        v.setOrdersToday(orders);
        v.setRevenueToday(revenue);
        return v;
    }
}
