package com.morningleaf.mvc.service.impl.report;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.response.SlotView;
import com.morningleaf.mvc.dto.report.response.AdminDashboardView;
import com.morningleaf.mvc.dto.report.response.ManagerDashboardView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.payment.PaymentRepository;
import com.morningleaf.mvc.repository.voucher.VoucherRepository;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.report.DashboardService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final BranchRepository branchRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final VoucherRepository voucherRepository;
    private final AccountService accountService;
    private final SlotService slotService;
    private final AppSettings settings;

    public DashboardServiceImpl(BranchRepository branchRepository, OrderRepository orderRepository,
                                PaymentRepository paymentRepository, VoucherRepository voucherRepository,
                                AccountService accountService, SlotService slotService, AppSettings settings) {
        this.branchRepository = branchRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.voucherRepository = voucherRepository;
        this.accountService = accountService;
        this.slotService = slotService;
        this.settings = settings;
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

    @Override
    public ManagerDashboardView buildManagerDashboard(Branch branch, LocalDate day) {
        ManagerDashboardView v = new ManagerDashboardView();
        if (branch == null) {
            v.setBranchAssigned(false);
            return v;
        }
        v.setBranchAssigned(true);
        v.setBranchName(branch.getBranchName());
        v.setBranchAddress(branch.getAddress());
        v.setBranchStatus(branch.getStatus().name());

        LocalDateTime now = LocalDateTime.now();
        int grace = settings.getLateGraceMinutes();

        List<Order> todayOrders = orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day);
        long activeCount = 0;
        long lateCount = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        for (Order o : todayOrders) {
            if (o.getStatus() == OrderStatus.EXPIRED) {
                continue;
            }
            activeCount++;
            if (o.getStatus().isFinished() && o.getTotalAmount() != null) {
                revenue = revenue.add(o.getTotalAmount());
            }
            if (o.getPromisedAt() != null
                    && o.getStatus() != OrderStatus.CANCELLED
                    && o.getStatus() != OrderStatus.REJECTED
                    && o.getStatus() != OrderStatus.NO_SHOW
                    && o.getStatus() != OrderStatus.DELIVERY_FAILED
                    && o.isLateAt(now, grace)) {
                lateCount++;
            }
        }

        v.setOrdersToday(activeCount);
        v.setRevenueToday(revenue);
        v.setLateOrdersToday(lateCount);
        v.setPendingBulkOrders(orderRepository
                .findByBranchAndOrderTypeAndStatusOrderByPickupDateAsc(branch, OrderType.BULK, OrderStatus.AWAITING_APPROVAL)
                .size());
        v.setPendingRefunds(paymentRepository.findPendingRefunds(branch).size());
        v.setStaffCount(accountService.findStaffOfBranch(branch).size());

        for (SlotView sv : slotService.slotsFor(branch, day, 1, OrderType.NORMAL)) {
            int maxOrders = sv.getSlot().getMaxOrders();
            int maxItems = sv.getSlot().getMaxItems();
            boolean ordersHigh = maxOrders > 0 && (sv.getUsedOrders() * 100L >= maxOrders * 80L);
            boolean itemsHigh = maxItems > 0 && (sv.getUsedItems() * 100L >= maxItems * 80L);
            if (ordersHigh || itemsHigh) {
                boolean full = sv.getRemainingOrders() == 0 || sv.getRemainingItems() == 0;
                String range = sv.getSlot().getStartTime().format(TIME_FMT)
                        + " – " + sv.getSlot().getEndTime().format(TIME_FMT);
                v.getAlmostFullSlots().add(new ManagerDashboardView.SlotRow(
                        range, sv.getUsedOrders(), maxOrders, sv.getUsedItems(), maxItems, full));
            }
        }
        return v;
    }
}
