package com.morningleaf.mvc.service.impl.report;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.report.ReportService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** F6: Revenue, order, slot, top-item, and KPI report builder (F-AD07, F-BM06). */
@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final AppSettings settings;

    public ReportServiceImpl(OrderRepository orderRepository,
                             BranchRepository branchRepository,
                             AppSettings settings) {
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
        this.settings = settings;
    }

    @Override
    public Map<String, Object> build(Branch branchOrNull, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(6);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        List<Order> source = branchOrNull != null
                ? orderRepository.findByBranchOrderByOrderDateDesc(branchOrNull)
                : orderRepository.findAllByOrderByOrderDateDesc();

        LocalDate finalStart = start;
        LocalDate finalEnd = end;
        List<Order> orders = source.stream()
                .filter(o -> o.getPickupDate() != null
                        && !o.getPickupDate().isBefore(finalStart)
                        && !o.getPickupDate().isAfter(finalEnd))
                .toList();

        // Initialize lazy collections inside the read-only transaction.
        for (Order o : orders) {
            o.getDishes().size();
            o.getCombos().size();
            o.getPayments().size();
        }

        LocalDateTime now = LocalDateTime.now();
        int graceMinutes = settings.getLateGraceMinutes();

        // 1. Daily revenue (COMPLETED / DELIVERED orders minus SUCCESS refunds) & daily order counts
        Map<LocalDate, BigDecimal> revenueByDay = new LinkedHashMap<>();
        Map<LocalDate, Long> ordersByDay = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            revenueByDay.put(d, BigDecimal.ZERO);
            ordersByDay.put(d, 0L);
        }

        for (Order o : orders) {
            LocalDate day = o.getPickupDate();
            ordersByDay.merge(day, 1L, Long::sum);
            if (o.getStatus().isFinished()) {
                BigDecimal net = netCompletedRevenue(o);
                revenueByDay.merge(day, net, BigDecimal::add);
            }
        }

        List<String> dailyLabels = revenueByDay.keySet().stream()
                .map(d -> d.format(DAY_FMT))
                .toList();
        List<BigDecimal> dailyRevenue = new ArrayList<>(revenueByDay.values());
        List<Long> dailyOrders = new ArrayList<>(ordersByDay.values());

        BigDecimal totalRevenue = dailyRevenue.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 2. Summary KPIs
        long totalOrders = orders.size();
        long completedOrders = orders.stream().filter(o -> o.getStatus().isFinished()).count();
        long noShowOrders = orders.stream().filter(o -> o.getStatus() == OrderStatus.NO_SHOW).count();

        List<Order> nonExpired = orders.stream()
                .filter(o -> o.getStatus() != OrderStatus.EXPIRED)
                .toList();
        long comboOrders = nonExpired.stream()
                .filter(o -> !o.getCombos().isEmpty())
                .count();

        List<Order> lateEligible = orders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED
                        && o.getStatus() != OrderStatus.REJECTED
                        && o.getStatus() != OrderStatus.EXPIRED)
                .toList();
        long lateOrders = lateEligible.stream()
                .filter(o -> o.getPromisedAt() != null && o.isLateAt(now, graceMinutes))
                .count();

        BigDecimal totalRefunded = orders.stream()
                .map(ReportServiceImpl::refundedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalVoucherDiscount = orders.stream()
                .filter(o -> o.getStatus().isFinished())
                .map(o -> o.getVoucherDiscount() != null ? o.getVoucherDiscount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPreOrderDiscount = orders.stream()
                .filter(o -> o.getStatus().isFinished())
                .map(o -> o.getPreOrderDiscount() != null ? o.getPreOrderDiscount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. Orders by status
        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        for (OrderStatus st : OrderStatus.values()) {
            long count = orders.stream().filter(o -> o.getStatus() == st).count();
            if (count > 0) {
                ordersByStatus.put(st.getLabel(), count);
            }
        }

        // 4. Orders by pickup slot + top items per slot
        Map<String, Long> ordersBySlot = new TreeMap<>();
        Map<String, Map<String, ItemAgg>> slotItemMaps = new TreeMap<>();
        for (Order o : orders) {
            String slotLabel = o.getSlot() != null
                    ? o.getSlot().getStartTime().format(TIME_FMT) + " – " + o.getSlot().getEndTime().format(TIME_FMT)
                    : "Chưa xếp khung giờ";
            ordersBySlot.merge(slotLabel, 1L, Long::sum);
        }
        for (Order o : lateEligible) {
            String slotLabel = o.getSlot() != null
                    ? o.getSlot().getStartTime().format(TIME_FMT) + " – " + o.getSlot().getEndTime().format(TIME_FMT)
                    : "Chưa xếp khung giờ";
            Map<String, ItemAgg> aggMap = slotItemMaps.computeIfAbsent(slotLabel, k -> new LinkedHashMap<>());
            for (OrderDish od : o.getDishes()) {
                String key = "DISH:" + od.getDish().getDishId();
                ItemAgg agg = aggMap.computeIfAbsent(key, k -> new ItemAgg(od.getDish().getDishName(), "DISH"));
                agg.add(od.getQuantity(), od.getLineTotal());
            }
            for (OrderCombo oc : o.getCombos()) {
                String key = "COMBO:" + oc.getCombo().getComboId();
                ItemAgg agg = aggMap.computeIfAbsent(key, k -> new ItemAgg(oc.getCombo().getComboName(), "COMBO"));
                agg.add(oc.getQuantity(), oc.getLineTotal());
            }
        }
        List<Map<String, Object>> slotTopItems = new ArrayList<>();
        for (Map.Entry<String, Long> entry : ordersBySlot.entrySet()) {
            String slotLabel = entry.getKey();
            Map<String, ItemAgg> aggMap = slotItemMaps.getOrDefault(slotLabel, Map.of());
            List<Map<String, Object>> topForSlot = aggMap.values().stream()
                    .sorted(Comparator.comparingLong((ItemAgg a) -> a.quantity).reversed()
                            .thenComparing(a -> a.revenue, Comparator.reverseOrder()))
                    .limit(3)
                    .map(ItemAgg::toMap)
                    .toList();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("slot", slotLabel);
            row.put("orders", entry.getValue());
            row.put("topItems", topForSlot);
            slotTopItems.add(row);
        }

        // 5. Top 5 dishes & combos (by quantity ordered on non-cancelled/non-rejected/non-expired orders)
        Map<String, ItemAgg> itemMap = new LinkedHashMap<>();
        for (Order o : lateEligible) {
            for (OrderDish od : o.getDishes()) {
                String key = "DISH:" + od.getDish().getDishId();
                ItemAgg agg = itemMap.computeIfAbsent(key, k -> new ItemAgg(od.getDish().getDishName(), "DISH"));
                agg.add(od.getQuantity(), od.getLineTotal());
            }
            for (OrderCombo oc : o.getCombos()) {
                String key = "COMBO:" + oc.getCombo().getComboId();
                ItemAgg agg = itemMap.computeIfAbsent(key, k -> new ItemAgg(oc.getCombo().getComboName(), "COMBO"));
                agg.add(oc.getQuantity(), oc.getLineTotal());
            }
        }

        List<Map<String, Object>> topItems = itemMap.values().stream()
                .sorted(Comparator.comparingLong((ItemAgg a) -> a.quantity).reversed()
                        .thenComparing(a -> a.revenue, Comparator.reverseOrder()))
                .limit(5)
                .map(ItemAgg::toMap)
                .toList();

        // 6. Branch comparison (when viewing all branches, includes CLOSED branches)
        List<Map<String, Object>> branchRows = new ArrayList<>();
        if (branchOrNull == null) {
            for (Branch b : branchRepository.findAllByOrderByBranchNameAsc()) {
                List<Order> bOrders = orders.stream()
                        .filter(o -> o.getBranch() != null && Objects.equals(o.getBranch().getBranchId(), b.getBranchId()))
                        .toList();
                long bTotal = bOrders.size();
                long bCompleted = bOrders.stream().filter(o -> o.getStatus().isFinished()).count();
                long bNoShow = bOrders.stream().filter(o -> o.getStatus() == OrderStatus.NO_SHOW).count();
                BigDecimal bRevenue = bOrders.stream()
                        .filter(o -> o.getStatus().isFinished())
                        .map(ReportServiceImpl::netCompletedRevenue)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal bRefunded = bOrders.stream()
                        .map(ReportServiceImpl::refundedAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("branchId", b.getBranchId());
                row.put("branchName", b.getBranchName());
                row.put("status", b.getStatus().name());
                row.put("orders", bTotal);
                row.put("completedOrders", bCompleted);
                row.put("noShowCount", bNoShow);
                row.put("revenue", bRevenue);
                row.put("refunded", bRefunded);
                branchRows.add(row);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", start);
        result.put("to", end);
        result.put("branchName", branchOrNull != null ? branchOrNull.getBranchName() : "Tất cả chi nhánh");
        result.put("totalOrders", totalOrders);
        result.put("completedOrders", completedOrders);
        result.put("totalRevenue", totalRevenue);
        result.put("totalRefunded", totalRefunded);
        result.put("totalVoucherDiscount", totalVoucherDiscount);
        result.put("totalPreOrderDiscount", totalPreOrderDiscount);
        result.put("comboRate", percent(comboOrders, nonExpired.size()));
        result.put("noShowRate", percent(noShowOrders, totalOrders));
        result.put("lateRate", percent(lateOrders, lateEligible.size()));
        result.put("dailyLabels", dailyLabels);
        result.put("dailyRevenue", dailyRevenue);
        result.put("dailyOrders", dailyOrders);
        result.put("statusLabels", new ArrayList<>(ordersByStatus.keySet()));
        result.put("statusCounts", new ArrayList<>(ordersByStatus.values()));
        result.put("ordersByStatus", ordersByStatus);
        result.put("slotLabels", new ArrayList<>(ordersBySlot.keySet()));
        result.put("slotCounts", new ArrayList<>(ordersBySlot.values()));
        result.put("ordersBySlot", ordersBySlot);
        result.put("slotTopItems", slotTopItems);
        result.put("topItems", topItems);
        result.put("branchRows", branchRows);
        return result;
    }

    private static BigDecimal netCompletedRevenue(Order order) {
        BigDecimal total = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        return total.subtract(refundedAmount(order)).max(BigDecimal.ZERO);
    }

    private static BigDecimal refundedAmount(Order order) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Payment p : order.getPayments()) {
            if (p.getPaymentType() == PaymentType.REFUND && p.getStatus() == PaymentStatus.SUCCESS && p.getAmount() != null) {
                sum = sum.add(p.getAmount());
            }
        }
        return sum;
    }

    private static double percent(long part, long whole) {
        if (whole <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(part * 100.0 / whole)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static final class ItemAgg {
        private final String name;
        private final String type;
        private long quantity;
        private BigDecimal revenue = BigDecimal.ZERO;

        private ItemAgg(String name, String type) {
            this.name = name;
            this.type = type;
        }

        private void add(int qty, BigDecimal lineTotal) {
            this.quantity += qty;
            if (lineTotal != null) {
                this.revenue = this.revenue.add(lineTotal);
            }
        }

        private Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", name);
            m.put("type", type);
            m.put("quantity", quantity);
            m.put("revenue", revenue);
            return m;
        }
    }
}
