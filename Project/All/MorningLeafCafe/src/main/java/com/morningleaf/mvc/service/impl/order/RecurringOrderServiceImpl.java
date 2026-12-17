package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.request.CheckoutDTO;
import com.morningleaf.mvc.dto.order.request.RecurringOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import com.morningleaf.mvc.entity.order.RecurringOrderItem;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.order.RecurringOrderRepository;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.order.RecurringOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Weekly recurring orders (A9, BR32). */
@Service
@Transactional(readOnly = true)
public class RecurringOrderServiceImpl implements RecurringOrderService {

    private static final Logger log = LoggerFactory.getLogger(RecurringOrderServiceImpl.class);

    /** Marks the line of the plan note that holds the last skip reason (the rest is the customer's note). */
    private static final String SKIP_PREFIX = "[Bỏ qua ";
    /** Prefix used by plans skipped before the interface was translated. */
    private static final String OLD_SKIP_PREFIX = "[Skipped ";
    private static final int NOTE_MAX = 500;

    private final RecurringOrderRepository recurringOrderRepository;
    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final PickupSlotRepository slotRepository;
    private final DishRepository dishRepository;
    private final ComboRepository comboRepository;
    private final BranchDishRepository branchDishRepository;
    private final OrderService orderService;
    private final TransactionTemplate transactionTemplate;

    public RecurringOrderServiceImpl(RecurringOrderRepository recurringOrderRepository, OrderRepository orderRepository,
                                     BranchRepository branchRepository, PickupSlotRepository slotRepository,
                                     DishRepository dishRepository, ComboRepository comboRepository,
                                     BranchDishRepository branchDishRepository, OrderService orderService,
                                     PlatformTransactionManager transactionManager) {
        this.recurringOrderRepository = recurringOrderRepository;
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
        this.slotRepository = slotRepository;
        this.dishRepository = dishRepository;
        this.comboRepository = comboRepository;
        this.branchDishRepository = branchDishRepository;
        this.orderService = orderService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public List<RecurringOrder> findByCustomer(Account customer) {
        return customer == null ? List.of() : recurringOrderRepository.findByCustomerOrderByCreatedAtDesc(customer);
    }

    @Override
    public RecurringOrder getForCustomer(Account customer, Integer id) {
        if (id == null || customer == null) {
            throw new NotFoundException("Không tìm thấy lịch đặt định kỳ");
        }
        RecurringOrder plan = recurringOrderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy lịch đặt định kỳ"));
        if (!Objects.equals(plan.getCustomer().getAccountId(), customer.getAccountId())) {
            throw new NotFoundException("Không tìm thấy lịch đặt định kỳ");
        }
        return plan;
    }

    @Override
    @Transactional
    public RecurringOrder create(Account customer, Cart cart, RecurringOrderDTO dto) {
        if (customer == null || customer.getRole() != Role.CUSTOMER) {
            throw new BusinessException("Chỉ khách hàng mới được tạo lịch đặt định kỳ");
        }
        if (cart == null || cart.isEmpty() || cart.getBranchId() == null) {
            throw new BusinessException("Giỏ hàng đang trống. Hãy thêm món trước khi tạo lịch đặt định kỳ.");
        }
        if (dto == null || dto.getSlotId() == null) {
            throw new BusinessException("Vui lòng chọn khung giờ nhận");
        }
        if (dto.getDays() == null || dto.getDays().isEmpty()) {
            throw new BusinessException("Vui lòng chọn ít nhất một ngày trong tuần");
        }
        LocalDate today = LocalDate.now();
        if (dto.getStartDate() == null || !dto.getStartDate().isAfter(today)) {
            throw new BusinessException("Ngày bắt đầu phải sau hôm nay");
        }
        if (dto.getEndDate() != null && dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu");
        }

        // The whole plan belongs to the cart's branch (BR28).
        Branch branch = branchRepository.findById(cart.getBranchId())
                .orElseThrow(() -> new BusinessException("Chi nhánh trong giỏ hàng không còn tồn tại"));
        if (!branch.isOpen()) {
            throw new BusinessException("Chi nhánh " + branch.getBranchName() + " hiện không nhận đơn");
        }
        PickupSlot slot = slotRepository.findById(dto.getSlotId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy khung giờ nhận"));
        if (!Objects.equals(slot.getBranch().getBranchId(), branch.getBranchId())) {
            throw new BusinessException("Khung giờ nhận không thuộc chi nhánh " + branch.getBranchName());
        }
        if (!slot.isActive()) {
            throw new BusinessException("Khung giờ này không còn nhận đơn");
        }

        RecurringOrder plan = new RecurringOrder();
        plan.setCustomer(customer);
        plan.setBranch(branch);
        plan.setSlot(slot);
        plan.setDaysOfWeek(dto.getDays().stream().distinct().sorted()
                .map(DayOfWeek::name).collect(Collectors.joining(",")));
        plan.setStartDate(dto.getStartDate());
        plan.setEndDate(dto.getEndDate());
        plan.setPaymentMethod(PaymentMethod.BANK_TRANSFER); // checkout takes QR payment only
        plan.setNote(dto.getNote());
        plan.setActive(true);

        // Copy the cart lines: each item is a dish OR a combo.
        for (CartLine line : cart.getLines()) {
            if (line.getQuantity() <= 0) {
                continue;
            }
            RecurringOrderItem item = new RecurringOrderItem();
            item.setRecurringOrder(plan);
            item.setQuantity(line.getQuantity());
            if (line.getType() == CartLine.Type.DISH) {
                Dish dish = dishRepository.findById(line.getRefId())
                        .orElseThrow(() -> new BusinessException("Một món trong giỏ không còn tồn tại"));
                if (branchDishRepository.findByBranchAndDish(branch, dish).isEmpty()) {
                    throw new BusinessException(dish.getDishName() + " không bán tại chi nhánh này");
                }
                item.setDish(dish);
            } else {
                Combo combo = comboRepository.findById(line.getRefId())
                        .orElseThrow(() -> new BusinessException("Một combo trong giỏ không còn tồn tại"));
                if (!Objects.equals(combo.getBranch().getBranchId(), branch.getBranchId())) {
                    throw new BusinessException("Combo " + combo.getComboName() + " không bán tại chi nhánh này");
                }
                item.setCombo(combo);
            }
            plan.getItems().add(item);
        }
        if (plan.getItems().isEmpty()) {
            throw new BusinessException("Giỏ hàng đang trống. Hãy thêm món trước khi tạo lịch đặt định kỳ.");
        }
        return recurringOrderRepository.save(plan);
    }

    @Override
    @Transactional
    public void pause(Account customer, Integer id) {
        RecurringOrder plan = getForCustomer(customer, id);
        if (isEnded(plan)) {
            throw new BusinessException("Lịch đặt định kỳ này đã kết thúc");
        }
        plan.setActive(false);
    }

    @Override
    @Transactional
    public void resume(Account customer, Integer id) {
        RecurringOrder plan = getForCustomer(customer, id);
        if (isEnded(plan)) {
            throw new BusinessException("Lịch đặt định kỳ này đã kết thúc nên không thể bật lại");
        }
        plan.setActive(true);
    }

    /** Stops the plan for good: inactive and ended (orders already generated stay, cancel them one by one). */
    @Override
    @Transactional
    public void cancel(Account customer, Integer id) {
        RecurringOrder plan = getForCustomer(customer, id);
        LocalDate yesterday = LocalDate.now().minusDays(1);
        plan.setActive(false);
        if (plan.getStartDate().isAfter(yesterday)) {
            plan.setStartDate(yesterday); // a plan that has not started yet: keep start <= end (ck_recurring_orders_dates)
        }
        if (plan.getEndDate() == null || plan.getEndDate().isAfter(yesterday)) {
            plan.setEndDate(yesterday);
        }
    }

    /**
     * Creates the orders of the given day, one per plan (BR32). Each plan runs in its own transaction
     * through the normal checkout, so every checkout rule applies. When checkout refuses (branch closed,
     * slot full, sold out, rate limit...) the day is skipped and the reason is kept for the customer.
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int generateOrdersFor(LocalDate day) {
        if (day == null) {
            return 0;
        }
        List<Integer> planIds = new ArrayList<>();
        for (RecurringOrder plan : recurringOrderRepository.findByActiveTrue()) {
            planIds.add(plan.getRecurringOrderId());
        }

        int created = 0;
        for (Integer planId : planIds) {
            try {
                Boolean done = transactionTemplate.execute(status -> generateOne(planId, day));
                if (Boolean.TRUE.equals(done)) {
                    created++;
                }
            } catch (BusinessException ex) {
                recordSkip(planId, day, ex.getMessage());
            } catch (RuntimeException ex) {
                log.warn("Recurring order {} could not be generated for {}: {}", planId, day, ex.getMessage());
                recordSkip(planId, day, "Lỗi không mong muốn, vui lòng liên hệ quán");
            }
        }
        return created;
    }

    // ------------------------------------------------------------------ helpers

    /** Runs inside one transaction. Returns true when an order was created, false when the plan does not run that day. */
    private boolean generateOne(Integer planId, LocalDate day) {
        RecurringOrder plan = recurringOrderRepository.findById(planId).orElse(null);
        if (plan == null || !plan.isActive()
                || day.isBefore(plan.getStartDate())
                || (plan.getEndDate() != null && day.isAfter(plan.getEndDate()))
                || !plan.runsOn(day.getDayOfWeek())
                || orderRepository.existsByRecurringOrderAndPickupDate(plan, day)) {
            return false;
        }

        Cart cart = new Cart();
        cart.setBranchId(plan.getBranch().getBranchId());
        for (RecurringOrderItem item : plan.getItems()) {
            if (item.getDish() != null) {
                cart.add(CartLine.Type.DISH, item.getDish().getDishId(), item.getQuantity());
            } else if (item.getCombo() != null) {
                cart.add(CartLine.Type.COMBO, item.getCombo().getComboId(), item.getQuantity());
            }
        }

        CheckoutDTO dto = new CheckoutDTO();
        dto.setPickupDate(day);
        dto.setSlotId(plan.getSlot().getSlotId());
        // Online orders are paid by QR only; older plans saved with CASH are generated the same way.
        dto.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        dto.setNote(customerNote(plan.getNote()));

        Order order = orderService.checkout(plan.getCustomer(), cart, dto);
        order.setRecurringOrder(plan);
        // The order is created the night before, when nobody is awake to pay within the usual hold time:
        // the customer can pay its QR until the pickup slot starts.
        if (order.getPaymentDeadline() != null) {
            LocalDateTime slotStart = day.atTime(plan.getSlot().getStartTime());
            if (slotStart.isAfter(order.getPaymentDeadline())) {
                order.setPaymentDeadline(slotStart);
            }
        }
        orderRepository.save(order);

        plan.setLastGeneratedDate(day);
        plan.setNote(customerNote(plan.getNote())); // a successful day clears the last skip reason
        return true;
    }

    /** Saves the skip reason on the plan in a fresh transaction (the failed checkout was rolled back). */
    private void recordSkip(Integer planId, LocalDate day, String reason) {
        try {
            transactionTemplate.executeWithoutResult(status -> recurringOrderRepository.findById(planId).ifPresent(plan -> {
                String own = customerNote(plan.getNote());
                String skip = SKIP_PREFIX + day + "] " + (reason == null ? "Không tạo được đơn" : reason);
                String note = own == null ? skip : own + "\n" + skip;
                plan.setNote(note.length() > NOTE_MAX ? note.substring(0, NOTE_MAX) : note);
            }));
        } catch (RuntimeException ex) {
            log.warn("Could not save skip reason of recurring order {}: {}", planId, ex.getMessage());
        }
    }

    /** The customer's own note, without the "[Skipped ...]" line added by the system. */
    private static String customerNote(String note) {
        if (note == null) {
            return null;
        }
        int idx = Math.max(note.indexOf(SKIP_PREFIX), note.indexOf(OLD_SKIP_PREFIX));
        String own = (idx < 0 ? note : note.substring(0, idx)).trim();
        return own.isEmpty() ? null : own;
    }

    private static boolean isEnded(RecurringOrder plan) {
        return plan.getEndDate() != null && plan.getEndDate().isBefore(LocalDate.now());
    }
}
