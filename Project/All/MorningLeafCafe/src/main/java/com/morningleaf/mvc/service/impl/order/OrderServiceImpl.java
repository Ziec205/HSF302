package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.order.Cart;
import com.morningleaf.mvc.dto.order.CartLine;
import com.morningleaf.mvc.dto.order.CartView;
import com.morningleaf.mvc.dto.order.CheckoutDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.account.AntiSpamService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.order.CartService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Order placement (A3) and order queries.
 * The status workflow, cancel / refund (A4) and the scheduled jobs (A5) are added in later tasks.
 */
@Service
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final PickupSlotRepository slotRepository;
    private final BranchDishRepository branchDishRepository;
    private final DishRepository dishRepository;
    private final ComboRepository comboRepository;
    private final SlotService slotService;
    private final AppSettings settings;
    // Implemented by other members (P6, V6, F9): looked up lazily so the app still starts before they are merged.
    private final ObjectProvider<CartService> cartServiceProvider;
    private final ObjectProvider<VoucherService> voucherServiceProvider;
    private final ObjectProvider<AntiSpamService> antiSpamServiceProvider;

    public OrderServiceImpl(OrderRepository orderRepository, BranchRepository branchRepository,
                            PickupSlotRepository slotRepository, BranchDishRepository branchDishRepository,
                            DishRepository dishRepository, ComboRepository comboRepository,
                            SlotService slotService, AppSettings settings,
                            ObjectProvider<CartService> cartServiceProvider,
                            ObjectProvider<VoucherService> voucherServiceProvider,
                            ObjectProvider<AntiSpamService> antiSpamServiceProvider) {
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
        this.slotRepository = slotRepository;
        this.branchDishRepository = branchDishRepository;
        this.dishRepository = dishRepository;
        this.comboRepository = comboRepository;
        this.slotService = slotService;
        this.settings = settings;
        this.cartServiceProvider = cartServiceProvider;
        this.voucherServiceProvider = voucherServiceProvider;
        this.antiSpamServiceProvider = antiSpamServiceProvider;
    }

    // ------------------------------------------------------------------ A3: checkout

    /**
     * Places one order for one branch and one pickup slot (BR07-BR16, BR28, BR29, BR33, S2-S7).
     * Everything runs in one transaction; the slot row is locked so two customers cannot take the last place.
     */
    @Override
    @Transactional
    public Order checkout(Account customer, Cart cart, CheckoutDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        if (customer == null || customer.getRole() != Role.CUSTOMER) {
            throw new BusinessException("Only customers can place orders");
        }
        if (customer.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Your account is locked, so you cannot place orders");
        }
        if (dto == null || dto.getPickupDate() == null || dto.getSlotId() == null || dto.getPaymentMethod() == null) {
            throw new BusinessException("Please choose a pickup date, a pickup slot and a payment method");
        }

        // 1) S3: rate limit on checkout attempts.
        AntiSpamService antiSpam = antiSpamServiceProvider.getIfAvailable();
        if (antiSpam != null) {
            antiSpam.checkCheckoutRate("account:" + customer.getAccountId(), null);
        }

        // 2) Cart not empty, branch open, pickup date within [today, today + max days].
        if (cart == null || cart.isEmpty() || cart.getBranchId() == null) {
            throw new BusinessException("Your cart is empty");
        }
        Branch branch = branchRepository.findById(cart.getBranchId())
                .orElseThrow(() -> new BusinessException("The branch of your cart no longer exists"));
        if (!branch.isOpen()) {
            throw new BusinessException("Branch " + branch.getBranchName() + " is not taking orders right now");
        }
        LocalDate day = dto.getPickupDate();
        if (day.isBefore(today)) {
            throw new BusinessException("The pickup date has already passed");
        }
        if (day.isAfter(today.plusDays(settings.getMaxDaysAhead()))) {
            throw new BusinessException("Orders can be placed at most " + settings.getMaxDaysAhead() + " days ahead");
        }

        // 3) Price the cart again on the server (BR13); stop when something cannot be sold.
        CartService cartService = cartServiceProvider.getIfAvailable();
        if (cartService == null) {
            throw new BusinessException("Checkout is not available yet. Please try again later.");
        }
        CartView view = cartService.price(cart, day);
        if (view == null || view.isEmpty()) {
            throw new BusinessException("Your cart is empty");
        }
        if (view.isHasUnavailable()) {
            throw new BusinessException("Some items in your cart are not available on this date. Please remove them first.");
        }

        // 4) NORMAL or BULK by size (9.2).
        OrderType type = cartService.classify(view);
        boolean bulk = type == OrderType.BULK;
        int quantity = view.getTotalQuantity();

        // 5) Lock the slot; it must belong to the cart's branch (BR28).
        PickupSlot slot = slotRepository.findByIdForUpdate(dto.getSlotId())
                .orElseThrow(() -> new BusinessException("Pickup slot not found"));
        if (!Objects.equals(slot.getBranch().getBranchId(), branch.getBranchId())) {
            throw new BusinessException("The pickup slot does not belong to branch " + branch.getBranchName());
        }
        if (!slot.isActive()) {
            throw new BusinessException("This pickup slot is no longer available");
        }

        // 6) Lead time: NORMAL >= 15 minutes, BULK >= 24 hours (BR10, 9.2).
        LocalDateTime promisedAt = slotService.slotStart(slot, day);
        if (bulk && promisedAt.isBefore(now.plusHours(settings.getBulkMinHoursAhead()))) {
            throw new BusinessException("Bulk orders (" + quantity + " items) must be placed at least "
                    + settings.getBulkMinHoursAhead() + " hours before pickup");
        }
        if (!bulk && promisedAt.isBefore(now.plusMinutes(settings.getMinMinutesBeforeSlot()))) {
            throw new BusinessException("Too late for this slot: order at least "
                    + settings.getMinMinutesBeforeSlot() + " minutes before pickup");
        }

        // 7) At most N open orders per customer (S2).
        long open = orderRepository.countByCustomerAndStatusIn(customer, OrderStatus.ACTIVE);
        if (open >= settings.getMaxActiveOrders()) {
            throw new BusinessException("You already have " + open + " open orders. Please wait until one is finished.");
        }

        // 8) Slot capacity (BR11), counted while the slot row is locked.
        long usedOrders = orderRepository.countOrdersInSlot(slot, day, OrderStatus.ACTIVE);
        if (usedOrders >= slot.getMaxOrders()) {
            throw new BusinessException("Pickup slot " + slot.getLabel() + " is full. Please choose another slot.");
        }
        long usedItems = orderRepository.sumItemsInSlot(slot, day, OrderStatus.ACTIVE);
        if (usedItems + quantity > slot.getMaxItems()) {
            long left = Math.max(0, slot.getMaxItems() - usedItems);
            throw new BusinessException(left == 0
                    ? "Pickup slot " + slot.getLabel() + " is full. Please choose another slot."
                    : "Pickup slot " + slot.getLabel() + " only has room for " + left + " more items.");
        }

        // Build the order lines from the database (prices frozen at order time).
        Order order = new Order();
        Map<Dish, Integer> portions = new LinkedHashMap<>();
        for (CartView.Line line : view.getLines()) {
            if (line.getType() == CartLine.Type.DISH) {
                Dish dish = dishRepository.findById(line.getId())
                        .orElseThrow(() -> new BusinessException("A dish in your cart no longer exists"));
                OrderDish od = new OrderDish();
                od.setOrder(order);
                od.setDish(dish);
                od.setQuantity(line.getQuantity());
                od.setUnitPrice(line.getUnitPrice());
                order.getDishes().add(od);
                portions.merge(dish, line.getQuantity(), Integer::sum);
            } else {
                Combo combo = comboRepository.findById(line.getId())
                        .orElseThrow(() -> new BusinessException("A combo in your cart no longer exists"));
                if (!Objects.equals(combo.getBranch().getBranchId(), branch.getBranchId())) {
                    throw new BusinessException("Combo " + combo.getComboName() + " is not sold at this branch");
                }
                OrderCombo oc = new OrderCombo();
                oc.setOrder(order);
                oc.setCombo(combo);
                oc.setQuantity(line.getQuantity());
                oc.setUnitPrice(line.getUnitPrice());
                oc.setOriginalUnitPrice(line.getOriginalUnitPrice());
                order.getCombos().add(oc);
                for (ComboDish cd : combo.getItems()) {
                    portions.merge(cd.getDish(), cd.getQuantity() * line.getQuantity(), Integer::sum);
                }
            }
        }

        // 9) Daily quota of every dish, single items and dishes inside combos (S7).
        for (Map.Entry<Dish, Integer> e : portions.entrySet()) {
            Dish dish = e.getKey();
            BranchDish bd = branchDishRepository.findByBranchAndDish(branch, dish)
                    .orElseThrow(() -> new BusinessException(dish.getDishName() + " is not sold at this branch"));
            if (!bd.isAvailable()) {
                throw new BusinessException(dish.getDishName() + " is sold out at this branch");
            }
            long ordered = orderRepository.sumDishOrdered(dish, branch, day, OrderStatus.ACTIVE)
                    + orderRepository.sumDishOrderedViaCombos(dish, branch, day, OrderStatus.ACTIVE);
            long left = Math.max(0, bd.getDailyQuota() - ordered);
            if (e.getValue() > left) {
                throw new BusinessException(left == 0
                        ? dish.getDishName() + " is sold out for " + day
                        : "Only " + left + " portions of " + dish.getDishName() + " are left for " + day);
            }
        }

        BigDecimal subTotal = view.getTotal(); // after combo savings (BR15)

        // 10) Payment method rules (S5, S6, 9.2).
        PaymentMethod method = dto.getPaymentMethod();
        if (method == PaymentMethod.CASH) {
            if (bulk) {
                throw new BusinessException("Bulk orders need an online deposit, cash is not accepted");
            }
            if (customer.getNoShowCount() >= settings.getNoShowPrepayThreshold()) {
                throw new BusinessException("Because of previous no-shows, please pay online for this order");
            }
        }

        // 11) Pre-order discount when placed far enough ahead (BR29).
        boolean preOrder = !promisedAt.isBefore(now.plusHours(settings.getPreOrderMinHours()));
        BigDecimal preOrderDiscount = preOrder ? percentOf(subTotal, settings.getPreOrderDiscountPercent()) : BigDecimal.ZERO;

        // 12) Voucher (BR33): validated against the sub total, used once the order exists.
        Voucher voucher = null;
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        VoucherService voucherService = null;
        if (dto.getVoucherCode() != null) {
            voucherService = voucherServiceProvider.getIfAvailable();
            if (voucherService == null) {
                throw new BusinessException("Vouchers are not available yet. Please remove the voucher code.");
            }
            voucher = voucherService.validate(customer, dto.getVoucherCode(), branch, subTotal);
            voucherDiscount = voucherService.discountFor(voucher, subTotal);
        }

        BigDecimal total = subTotal.subtract(preOrderDiscount).subtract(voucherDiscount).max(BigDecimal.ZERO);

        // S6: a new customer may pay cash only for small orders.
        if (method == PaymentMethod.CASH && customer.getCompletedOrders() == 0
                && total.compareTo(settings.getNewCustomerCashLimit()) > 0) {
            throw new BusinessException("For your first order, cash is only accepted up to "
                    + settings.getNewCustomerCashLimit().toPlainString() + ". Please pay online.");
        }

        // 13) Create the order.
        order.setCustomer(customer);
        order.setBranch(branch);
        order.setSlot(slot);
        order.setOrderDate(now);
        order.setPickupDate(day);
        order.setPromisedAt(promisedAt);
        order.setOrderType(type);
        order.setPreOrder(preOrder);
        order.setSubTotal(subTotal);
        order.setPreOrderDiscount(preOrderDiscount);
        order.setVoucher(voucher);
        order.setVoucherDiscount(voucherDiscount);
        order.setTotalAmount(total);
        order.setTotalQuantity(quantity);
        order.setPaymentMethod(method);
        order.setNote(dto.getNote());
        order.setStatus(bulk ? OrderStatus.AWAITING_APPROVAL : OrderStatus.PENDING);
        order.setDepositRequired(bulk ? percentOf(total, settings.getBulkDepositPercent()) : BigDecimal.ZERO);

        BigDecimal dueOnline = bulk ? order.getDepositRequired() : (method == PaymentMethod.CASH ? BigDecimal.ZERO : total);
        if (dueOnline.signum() > 0) {
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setPaymentType(bulk ? PaymentType.DEPOSIT : PaymentType.FULL);
            payment.setPaymentMethod(method);
            payment.setAmount(dueOnline);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setCreatedAt(now);
            order.getPayments().add(payment);
            // S4: unpaid online orders expire after the hold time, never later than pickup.
            LocalDateTime deadline = now.plusMinutes(settings.getPaymentHoldMinutes());
            order.setPaymentDeadline(deadline.isAfter(promisedAt) ? promisedAt : deadline);
            order.setPaymentStatus(OrderPaymentStatus.UNPAID);
        } else if (total.signum() == 0) {
            order.setPaymentStatus(OrderPaymentStatus.PAID); // fully covered by discounts
        } else {
            order.setPaymentStatus(OrderPaymentStatus.UNPAID); // cash at the counter
        }

        Order saved = orderRepository.save(order);
        if (voucher != null) {
            voucherService.markUsed(voucher, customer, saved);
        }
        return saved;
    }

    // ------------------------------------------------------------------ queries

    @Override
    public Order getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Order not found");
        }
        Order order = orderRepository.findById(id).orElseThrow(() -> new NotFoundException("Order not found"));
        loadLines(order);
        return order;
    }

    @Override
    public Order getForCustomer(Account customer, Integer orderId) {
        Order order = getById(orderId);
        if (customer == null || !Objects.equals(order.getCustomer().getAccountId(), customer.getAccountId())) {
            throw new NotFoundException("Order not found");
        }
        return order;
    }

    @Override
    public Order getForBranchUser(Account user, Integer orderId) {
        Order order = getById(orderId);
        if (user == null || user.getRole() == Role.CUSTOMER) {
            throw new NotFoundException("Order not found");
        }
        if (user.getRole() != Role.ADMIN && (user.getBranch() == null
                || !Objects.equals(user.getBranch().getBranchId(), order.getBranch().getBranchId()))) {
            throw new NotFoundException("Order not found");
        }
        return order;
    }

    @Override
    public List<Order> findByCustomer(Account customer) {
        return customer == null ? List.of() : orderRepository.findByCustomerOrderByOrderDateDesc(customer);
    }

    @Override
    public List<Order> findQueue(Branch branch, LocalDate day) {
        if (branch == null || day == null) {
            return List.of();
        }
        return orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day);
    }

    @Override
    public List<Order> findPendingBulk(Branch branch) {
        if (branch == null) {
            return orderRepository.findByOrderTypeAndStatusOrderByPickupDateAsc(OrderType.BULK, OrderStatus.AWAITING_APPROVAL);
        }
        return orderRepository.findByBranchAndOrderTypeAndStatusOrderByPickupDateAsc(branch, OrderType.BULK,
                OrderStatus.AWAITING_APPROVAL);
    }

    @Override
    public List<Order> findByBranch(Branch branch) {
        return branch == null ? List.of() : orderRepository.findByBranchOrderByOrderDateDesc(branch);
    }

    @Override
    public List<Order> findAll() {
        return orderRepository.findAllByOrderByOrderDateDesc();
    }

    @Override
    public boolean isLate(Order order) {
        return order != null && order.getPromisedAt() != null
                && order.isLateAt(LocalDateTime.now(), settings.getLateGraceMinutes());
    }

    // ------------------------------------------------------------------ A4 / A5 (not done yet)

    @Override
    @Transactional
    public void cancelByCustomer(Account customer, Integer orderId) {
        throw notYet("Cancelling an order");
    }

    @Override
    @Transactional
    public void cancelByStore(Account user, Integer orderId, String reason) {
        throw notYet("Cancelling an order");
    }

    @Override
    @Transactional
    public void changeStatus(Account user, Integer orderId, OrderStatus target, String reason) {
        throw notYet("Changing the order status");
    }

    @Override
    @Transactional
    public void approveBulk(Account manager, Integer orderId) {
        throw notYet("Approving bulk orders");
    }

    @Override
    @Transactional
    public void rejectBulk(Account manager, Integer orderId, String reason) {
        throw notYet("Rejecting bulk orders");
    }

    @Override
    @Transactional
    public int expireUnpaidOrders() {
        return 0; // A5
    }

    @Override
    @Transactional
    public int compensateLateOrders() {
        return 0; // A5
    }

    // ------------------------------------------------------------------ helpers

    /** Amount x percent / 100, rounded to whole money units (VND). */
    private static BigDecimal percentOf(BigDecimal amount, int percent) {
        return amount.multiply(BigDecimal.valueOf(percent)).divide(HUNDRED, 0, RoundingMode.HALF_UP);
    }

    /** Lazy lists are read while the transaction is open (open-in-view is off). */
    private static void loadLines(Order order) {
        order.getDishes().size();
        order.getCombos().size();
        order.getPayments().size();
    }

    private static BusinessException notYet(String action) {
        return new BusinessException(action + " is not available yet.");
    }
}
