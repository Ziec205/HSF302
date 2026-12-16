package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.dto.order.request.CheckoutDTO;
import com.morningleaf.mvc.dto.order.response.DeliveryQuote;
import com.morningleaf.mvc.dto.order.request.StaffCreateOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.DeliveryFailReason;
import com.morningleaf.mvc.entity.order.FulfillmentType;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.order.RejectReason;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.account.AntiSpamService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.order.CartService;
import com.morningleaf.mvc.service.order.DeliveryService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.payment.PaymentService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Order placement (A3), order queries, the status workflow with cancel / refund (A4)
 * and the scheduled jobs for unpaid and late orders (A5).
 */
@Service
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final PickupSlotRepository slotRepository;
    private final BranchDishRepository branchDishRepository;
    private final DishRepository dishRepository;
    private final ComboRepository comboRepository;
    private final SlotService slotService;
    private final AppSettings settings;
    private final PaymentService paymentService;
    private final AccountService accountService;
    private final DeliveryService deliveryService;
    // Implemented by other members (P6, V6, F9): looked up lazily so the app still starts before they are merged.
    private final ObjectProvider<CartService> cartServiceProvider;
    private final ObjectProvider<VoucherService> voucherServiceProvider;
    private final ObjectProvider<AntiSpamService> antiSpamServiceProvider;

    public OrderServiceImpl(OrderRepository orderRepository, BranchRepository branchRepository,
                            PickupSlotRepository slotRepository, BranchDishRepository branchDishRepository,
                            DishRepository dishRepository, ComboRepository comboRepository,
                            SlotService slotService, AppSettings settings, PaymentService paymentService,
                            AccountService accountService, DeliveryService deliveryService,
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
        this.paymentService = paymentService;
        this.accountService = accountService;
        this.deliveryService = deliveryService;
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

        boolean guest = (customer == null);
        if (!guest) {
            if (customer.getRole() != Role.CUSTOMER) {
                throw new BusinessException("Only customers can place orders");
            }
            if (customer.getStatus() != AccountStatus.ACTIVE) {
                throw new BusinessException("Your account is locked, so you cannot place orders");
            }
            if (customer.getPhone() == null || customer.getPhone().isBlank()) {
                throw new BusinessException("Please add your phone number in My Profile before placing an order");
            }
        }
        if (dto == null || dto.getPickupDate() == null || dto.getSlotId() == null || dto.getPaymentMethod() == null) {
            throw new BusinessException("Please choose a pickup date, a pickup slot and a payment method");
        }

        PaymentMethod method = PaymentMethod.normalize(dto.getPaymentMethod());
        Account owner;
        if (guest) {
            if (dto.getGuestName() == null || dto.getGuestName().isBlank()) {
                throw new BusinessException("Please enter your full name");
            }
            if (dto.getGuestPhone() == null || !dto.getGuestPhone().matches("^0\\d{9,10}$")) {
                throw new BusinessException("Please enter a valid phone number (starts with 0, 10–11 digits)");
            }
            if (method != PaymentMethod.BANK_TRANSFER) {
                throw new BusinessException("Guest orders can only be paid via Bank Transfer QR");
            }
            if (dto.getVoucherCode() != null) {
                throw new BusinessException("Please sign in to apply a voucher");
            }
            owner = accountService.getOrCreateWalkInCustomer();
        } else {
            owner = customer;
        }

        // 1) S3: rate limit on checkout attempts.
        AntiSpamService antiSpam = antiSpamServiceProvider.getIfAvailable();
        if (antiSpam != null) {
            String rateKey = guest ? ("guest:" + dto.getGuestPhone()) : ("account:" + owner.getAccountId());
            antiSpam.checkCheckoutRate(rateKey, null);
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

        // 2b) Delivery: recipient, address and a point inside the branch delivery radius (Haversine).
        boolean delivery = dto.isDelivery();
        DeliveryQuote quote = null;
        String recipientName = null;
        String recipientPhone = null;
        if (delivery) {
            recipientName = dto.getRecipientName() != null ? dto.getRecipientName()
                    : (guest ? dto.getGuestName() : owner.getFullName());
            recipientPhone = dto.getRecipientPhone() != null ? dto.getRecipientPhone()
                    : (guest ? dto.getGuestPhone() : owner.getPhone());
            if (recipientName == null || recipientName.isBlank()) {
                throw new BusinessException("Please enter the recipient name");
            }
            if (recipientPhone == null || !recipientPhone.matches("^0\\d{9,10}$")) {
                throw new BusinessException("Please enter a valid recipient phone number (starts with 0, 10–11 digits)");
            }
            if (dto.getDeliveryAddress() == null) {
                throw new BusinessException("Please enter the delivery address");
            }
            quote = deliveryService.quote(branch, dto.getDeliveryLat(), dto.getDeliveryLng());
            if (!quote.isInRange()) {
                throw new BusinessException(outOfRangeMessage(branch, quote, dto));
            }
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
        if (slot.getStartTime().isBefore(branch.getOpenTime()) || slot.getEndTime().isAfter(branch.getCloseTime())) {
            throw new BusinessException("This pickup slot is outside branch working hours (" + branch.getHoursLabel() + ")");
        }
        if (day.equals(today) && !slot.getEndTime().isAfter(now.toLocalTime())) {
            throw new BusinessException("This pickup slot has already ended. Please choose an upcoming slot or another date.");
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

        // 7) At most N open orders per registered customer (S2).
        if (!guest) {
            long open = orderRepository.countByCustomerAndStatusIn(owner, OrderStatus.ACTIVE);
            if (open >= settings.getMaxActiveOrders()) {
                throw new BusinessException("You already have " + open + " open orders. Please wait until one is finished.");
            }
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

        // 10) Every online order is paid up front by QR: the full amount for small orders,
        //     a deposit for larger ones (the rest is paid at the counter). Cash is for counter orders only.
        if (method == PaymentMethod.CASH) {
            throw new BusinessException("Online orders are paid by Bank Transfer QR. Cash is only accepted for orders placed at the counter.");
        }
        boolean deposit = bulk || settings.needsDeposit(quantity);
        BigDecimal deliveryFee = delivery ? quote.getFee() : BigDecimal.ZERO;

        // 11) Pre-order discount when placed far enough ahead (BR29).
        boolean preOrder = !promisedAt.isBefore(now.plusHours(settings.getPreOrderMinHours()));
        BigDecimal preOrderDiscount = preOrder ? percentOf(subTotal, settings.getPreOrderDiscountPercent()) : BigDecimal.ZERO;

        // 12) Voucher (BR33): validated against the sub total, used once the order exists.
        Voucher voucher = null;
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        VoucherService voucherService = null;
        if (!guest && dto.getVoucherCode() != null) {
            voucherService = voucherServiceProvider.getIfAvailable();
            if (voucherService == null) {
                throw new BusinessException("Vouchers are not available yet. Please remove the voucher code.");
            }
            voucher = voucherService.validate(owner, dto.getVoucherCode(), branch, subTotal);
            if (voucher.isBuyXGetY()) {
                if (!voucherService.isCartEligibleForBuyXGetY(voucher, view)) {
                    throw new BusinessException("Cần mua ít nhất " + voucher.getBuyQuantity() + " × "
                            + voucher.getBuyDish().getDishName() + " để dùng voucher này");
                }
                Dish giftDish = voucher.getGiftDish();
                int giftQty = voucher.getGiftQuantity();
                BranchDish giftBd = branchDishRepository.findByBranchAndDish(branch, giftDish)
                        .orElseThrow(() -> new BusinessException("Món tặng kèm " + giftDish.getDishName() + " không bán tại chi nhánh này"));
                if (!giftBd.isAvailable()) {
                    throw new BusinessException("Món tặng kèm " + giftDish.getDishName() + " hiện đã hết hàng tại chi nhánh này");
                }
                long giftOrdered = orderRepository.sumDishOrdered(giftDish, branch, day, OrderStatus.ACTIVE)
                        + orderRepository.sumDishOrderedViaCombos(giftDish, branch, day, OrderStatus.ACTIVE);
                long giftLeft = Math.max(0, giftBd.getDailyQuota() - giftOrdered);
                int totalGiftDishNeeded = portions.getOrDefault(giftDish, 0) + giftQty;
                if (totalGiftDishNeeded > giftLeft) {
                    throw new BusinessException("Món tặng kèm " + giftDish.getDishName() + " không đủ số lượng cho ngày " + day);
                }
                OrderDish giftOd = new OrderDish();
                giftOd.setOrder(order);
                giftOd.setDish(giftDish);
                giftOd.setQuantity(giftQty);
                giftOd.setUnitPrice(giftDish.getPrice());
                order.getDishes().add(giftOd);
                portions.merge(giftDish, giftQty, Integer::sum);
                quantity += giftQty;

                BigDecimal giftLineTotal = voucherService.giftValueFor(voucher);
                subTotal = subTotal.add(giftLineTotal);
                voucherDiscount = giftLineTotal;
            } else {
                voucherDiscount = voucherService.discountFor(voucher, subTotal);
            }
        }

        // The delivery fee is not discounted by the pre-order discount or the voucher.
        BigDecimal total = subTotal.subtract(preOrderDiscount).subtract(voucherDiscount).max(BigDecimal.ZERO).add(deliveryFee);

        // 13) Create the order.
        order.setCustomer(owner);
        if (guest) {
            order.setGuestName(dto.getGuestName());
            order.setGuestPhone(dto.getGuestPhone());
        }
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
        if (delivery) {
            order.setFulfillmentType(FulfillmentType.DELIVERY);
            order.setRecipientName(recipientName.trim());
            order.setRecipientPhone(recipientPhone.trim());
            order.setDeliveryAddress(dto.getDeliveryAddress());
            order.setDeliveryLat(dto.getDeliveryLat());
            order.setDeliveryLng(dto.getDeliveryLng());
            order.setDeliveryDistanceKm(quote.getDistanceKm());
            order.setDeliveryFee(deliveryFee);
        }
        order.setStatus(bulk ? OrderStatus.AWAITING_APPROVAL : OrderStatus.PENDING);
        order.setDepositRequired(deposit ? percentOf(total, settings.getBulkDepositPercent()) : BigDecimal.ZERO);

        // Up to full-prepay-max-items items: 100% now. More: the deposit now, the rest at pickup.
        // Delivery orders are always paid in full now: there is no counter to pay the rest at.
        // (depositRequired is still set, so a late cancel keeps the same share as for pickup, BR31.)
        boolean payDepositOnly = deposit && !delivery;
        BigDecimal dueOnline = payDepositOnly ? order.getDepositRequired() : total;
        if (dueOnline.signum() > 0) {
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setPaymentType(payDepositOnly ? PaymentType.DEPOSIT : PaymentType.FULL);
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
            order.setPaymentStatus(OrderPaymentStatus.UNPAID);
        }

        Order saved = orderRepository.save(order);
        if (voucher != null) {
            voucherService.markUsed(voucher, owner, saved);
        }
        return saved;
    }

    @Override
    @Transactional
    public Order createByStaff(Account staff, StaffCreateOrderDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        if (staff == null || (staff.getRole() != Role.STAFF && staff.getRole() != Role.MANAGER)) {
            throw new BusinessException("Only branch staff or managers can create counter orders");
        }
        if (staff.getBranch() == null) {
            throw new BusinessException("Your account is not assigned to any branch");
        }
        if (dto == null || dto.getPickupDate() == null || dto.getSlotId() == null || dto.getPaymentMethod() == null) {
            throw new BusinessException("Please choose a pickup date, pickup slot, and payment method");
        }

        Branch branch = branchRepository.findById(staff.getBranch().getBranchId())
                .orElseThrow(() -> new BusinessException("Your assigned branch no longer exists"));
        if (!branch.isOpen()) {
            throw new BusinessException("Branch " + branch.getBranchName() + " is not open for orders");
        }

        LocalDate day = dto.getPickupDate();
        if (day.isBefore(today)) {
            throw new BusinessException("The pickup date has already passed");
        }
        if (day.isAfter(today.plusDays(settings.getMaxDaysAhead()))) {
            throw new BusinessException("Orders can be placed at most " + settings.getMaxDaysAhead() + " days ahead");
        }

        Account customer;
        if (dto.isRegisteredMode()) {
            if (dto.getCustomerId() == null) {
                throw new BusinessException("Please search and select a registered customer, or switch to Walk-in Guest");
            }
            customer = accountService.getById(dto.getCustomerId());
            if (customer.getRole() != Role.CUSTOMER) {
                throw new BusinessException("Selected account is not a customer");
            }
            if (customer.getStatus() != AccountStatus.ACTIVE) {
                throw new BusinessException("Selected customer account is locked");
            }
        } else {
            customer = accountService.getOrCreateWalkInCustomer();
        }

        Cart cart = new Cart();
        cart.setBranchId(branch.getBranchId());
        if (dto.getDishQty() != null) {
            for (Map.Entry<Integer, Integer> entry : dto.getDishQty().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                    cart.add(CartLine.Type.DISH, entry.getKey(), entry.getValue());
                }
            }
        }
        if (dto.getComboQty() != null) {
            for (Map.Entry<Integer, Integer> entry : dto.getComboQty().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                    cart.add(CartLine.Type.COMBO, entry.getKey(), entry.getValue());
                }
            }
        }
        if (cart.isEmpty()) {
            throw new BusinessException("Please select at least one dish or combo");
        }

        CartService cartService = cartServiceProvider.getIfAvailable();
        if (cartService == null) {
            throw new BusinessException("Order pricing is not available yet");
        }
        CartView view = cartService.price(cart, day);
        if (view == null || view.isEmpty()) {
            throw new BusinessException("Please select at least one dish or combo");
        }
        if (view.isHasUnavailable()) {
            throw new BusinessException("Some selected items are not available on this date");
        }

        OrderType type = cartService.classify(view);
        boolean bulk = type == OrderType.BULK;
        int quantity = view.getTotalQuantity();

        PickupSlot slot = slotRepository.findByIdForUpdate(dto.getSlotId())
                .orElseThrow(() -> new BusinessException("Pickup slot not found"));
        if (!Objects.equals(slot.getBranch().getBranchId(), branch.getBranchId())) {
            throw new BusinessException("The pickup slot does not belong to branch " + branch.getBranchName());
        }
        if (!slot.isActive()) {
            throw new BusinessException("This pickup slot is no longer available");
        }
        if (slot.getStartTime().isBefore(branch.getOpenTime()) || slot.getEndTime().isAfter(branch.getCloseTime())) {
            throw new BusinessException("This pickup slot is outside branch working hours (" + branch.getHoursLabel() + ")");
        }
        if (day.equals(today) && !slot.getEndTime().isAfter(now.toLocalTime())) {
            throw new BusinessException("This pickup slot has already ended. Please choose an upcoming slot or another date.");
        }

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

        Order order = new Order();
        Map<Dish, Integer> portions = new LinkedHashMap<>();
        for (CartView.Line line : view.getLines()) {
            if (line.getType() == CartLine.Type.DISH) {
                Dish dish = dishRepository.findById(line.getId())
                        .orElseThrow(() -> new BusinessException("A selected dish no longer exists"));
                OrderDish od = new OrderDish();
                od.setOrder(order);
                od.setDish(dish);
                od.setQuantity(line.getQuantity());
                od.setUnitPrice(line.getUnitPrice());
                order.getDishes().add(od);
                portions.merge(dish, line.getQuantity(), Integer::sum);
            } else {
                Combo combo = comboRepository.findById(line.getId())
                        .orElseThrow(() -> new BusinessException("A selected combo no longer exists"));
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

        BigDecimal subTotal = view.getTotal();
        LocalDateTime promisedAt = slotService.slotStart(slot, day);
        boolean preOrder = !promisedAt.isBefore(now.plusHours(settings.getPreOrderMinHours()));
        BigDecimal preOrderDiscount = preOrder ? percentOf(subTotal, settings.getPreOrderDiscountPercent()) : BigDecimal.ZERO;

        Voucher voucher = null;
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        VoucherService voucherService = null;
        if (dto.getVoucherCode() != null) {
            if (!dto.isRegisteredMode()) {
                throw new BusinessException("Vouchers can only be applied for registered customers");
            }
            voucherService = voucherServiceProvider.getIfAvailable();
            if (voucherService == null) {
                throw new BusinessException("Vouchers are not available yet. Please remove the voucher code.");
            }
            voucher = voucherService.validate(customer, dto.getVoucherCode(), branch, subTotal);
            voucherDiscount = voucherService.discountFor(voucher, subTotal);
        }

        BigDecimal total = subTotal.subtract(preOrderDiscount).subtract(voucherDiscount).max(BigDecimal.ZERO);

        String combinedNote = buildStaffOrderNote(dto);
        order.setCustomer(customer);
        order.setStaff(staff);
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
        order.setPaymentMethod(dto.getPaymentMethod());
        order.setNote(combinedNote);
        if (!dto.isRegisteredMode()) {
            order.setGuestName(dto.getGuestName());
            order.setGuestPhone(dto.getGuestPhone());
        }
        order.setStatus(bulk ? OrderStatus.AWAITING_APPROVAL : OrderStatus.CONFIRMED);
        order.setDepositRequired(bulk ? percentOf(total, settings.getBulkDepositPercent()) : BigDecimal.ZERO);

        if (total.signum() == 0) {
            order.setPaymentStatus(OrderPaymentStatus.PAID);
        } else if (dto.isPaidNow()) {
            PaymentMethod method = dto.getPaymentMethod();
            if (method != PaymentMethod.CASH && dto.getTransactionCode() == null) {
                throw new BusinessException("Please enter the transaction code for " + method + " payment");
            }
            BigDecimal payAmount = bulk ? order.getDepositRequired() : total;
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setPaymentType(bulk ? PaymentType.DEPOSIT : PaymentType.FULL);
            payment.setPaymentMethod(method);
            payment.setAmount(payAmount);
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionCode(method == PaymentMethod.CASH ? "CASH" : dto.getTransactionCode());
            payment.setProcessedBy(staff);
            payment.setPaidAt(now);
            payment.setCreatedAt(now);
            paymentService.assignReceivingAccount(payment);
            order.getPayments().add(payment);
            order.setPaymentStatus(bulk ? OrderPaymentStatus.DEPOSIT_PAID : OrderPaymentStatus.PAID);
        } else {
            order.setPaymentStatus(OrderPaymentStatus.UNPAID);
        }

        Order saved = orderRepository.save(order);
        if (voucher != null) {
            voucherService.markUsed(voucher, customer, saved);
        }
        return saved;
    }

    /** Out of the delivery area: says how far it is and which branch (if any) can deliver there instead. */
    private String outOfRangeMessage(Branch branch, DeliveryQuote quote, CheckoutDTO dto) {
        StringBuilder sb = new StringBuilder();
        if (!branch.isDelivering()) {
            sb.append(branch.getBranchName()).append(" does not deliver.");
        } else {
            sb.append("This address is ").append(quote.getDistanceKm().stripTrailingZeros().toPlainString())
                    .append(" km from ").append(branch.getBranchName()).append(", outside its ")
                    .append(quote.getRadiusKm().stripTrailingZeros().toPlainString()).append(" km delivery area.");
        }
        List<DeliveryQuote> others = deliveryService.deliveringBranches(dto.getDeliveryLat(), dto.getDeliveryLng()).stream()
                .filter(q -> !Objects.equals(q.getBranchId(), branch.getBranchId()))
                .toList();
        if (!others.isEmpty()) {
            DeliveryQuote nearest = others.get(0);
            sb.append(" ").append(nearest.getBranchName()).append(" (")
                    .append(nearest.getDistanceKm().stripTrailingZeros().toPlainString())
                    .append(" km) can deliver there.");
        }
        sb.append(" You can also choose pickup instead.");
        return sb.toString();
    }

    /** Staff note of a counter order (guest name/phone are kept in their own columns). */
    private static String buildStaffOrderNote(StaffCreateOrderDTO dto) {
        String note = dto.getNote();
        if (note == null || note.isBlank()) {
            return null;
        }
        note = note.trim();
        return note.length() > 500 ? note.substring(0, 500) : note;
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
        return customer == null ? List.of() : loadAll(orderRepository.findByCustomerOrderByOrderDateDesc(customer));
    }

    @Override
    public List<Order> findQueue(Branch branch, LocalDate day) {
        if (branch == null || day == null) {
            return List.of();
        }
        return loadAll(orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day));
    }

    @Override
    public List<Order> findPendingBulk(Branch branch) {
        if (branch == null) {
            return loadAll(orderRepository.findByOrderTypeAndStatusOrderByPickupDateAsc(
                    OrderType.BULK, OrderStatus.AWAITING_APPROVAL));
        }
        return loadAll(orderRepository.findByBranchAndOrderTypeAndStatusOrderByPickupDateAsc(
                branch, OrderType.BULK, OrderStatus.AWAITING_APPROVAL));
    }

    @Override
    public List<Order> findByBranch(Branch branch) {
        return branch == null ? List.of() : loadAll(orderRepository.findByBranchOrderByOrderDateDesc(branch));
    }

    @Override
    public List<Order> findAll() {
        return loadAll(orderRepository.findAllByOrderByOrderDateDesc());
    }

    @Override
    public boolean isLate(Order order) {
        return order != null && order.getPromisedAt() != null
                && order.isLateAt(LocalDateTime.now(), settings.getLateGraceMinutes());
    }

    // ------------------------------------------------------------------ A4: status workflow, cancel, refund

    /** Statuses the customer may still cancel from (BR31). */
    private static final Set<OrderStatus> CUSTOMER_CANCELLABLE =
            EnumSet.of(OrderStatus.PENDING, OrderStatus.AWAITING_APPROVAL, OrderStatus.CONFIRMED);

    @Override
    public BigDecimal refundIfCancelledNow(Order order) {
        if (order == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal paid = order.getPaidAmount().max(BigDecimal.ZERO);
        return paid.subtract(keptOnCustomerCancel(order, LocalDateTime.now())).max(BigDecimal.ZERO);
    }

    /**
     * BR31: cancelled at least N hours before pickup -> everything back;
     * later -> the deposit is kept and the rest is refunded.
     */
    @Override
    @Transactional
    public void cancelByCustomer(Account customer, Integer orderId) {
        Order order = getForCustomer(customer, orderId);
        if (!CUSTOMER_CANCELLABLE.contains(order.getStatus())) {
            throw new BusinessException("Order " + order.getCode() + " is " + order.getStatus().getLabel()
                    + " and can no longer be cancelled");
        }
        LocalDateTime now = LocalDateTime.now();
        BigDecimal kept = keptOnCustomerCancel(order, now);

        paymentService.cancelPending(order);
        BigDecimal paid = order.getPaidAmount().max(BigDecimal.ZERO);
        BigDecimal refund = paid.subtract(kept).max(BigDecimal.ZERO);
        String reason = kept.signum() > 0
                ? "Cancelled by customer less than " + settings.getFreeCancelHours() + " hours before pickup, deposit kept"
                : "Cancelled by customer";

        closeOrder(order, OrderStatus.CANCELLED, reason, now);
        Account owner = order.getCustomer();
        owner.setCancelCount(owner.getCancelCount() + 1);
        if (refund.signum() > 0) {
            paymentService.requestRefund(order, customer, refund, reason);
        } else {
            paymentService.recalculate(order);
        }
    }

    /** Store cancels (sold out, branch closed): full refund + a compensation voucher (BR31). */
    @Override
    @Transactional
    public void cancelByStore(Account user, Integer orderId, String reason) {
        Order order = getForBranchUser(user, orderId);
        String why = requireReason(reason, "Please give a reason for cancelling the order");
        if (!order.getStatus().canMoveTo(OrderStatus.CANCELLED)) {
            throw new BusinessException("Order " + order.getCode() + " is " + order.getStatus().getLabel()
                    + " and can no longer be cancelled");
        }
        LocalDateTime now = LocalDateTime.now();
        assignStaff(order, user);
        refundAll(order, user, "Cancelled by store: " + why);
        closeOrder(order, OrderStatus.CANCELLED, "Cancelled by store: " + why, now);
        issueVoucher(order, VoucherPurpose.CANCEL_COMPENSATION, "Sorry, order " + order.getCode() + " was cancelled by the store");
    }

    /** Statuses an Admin may cancel in bulk when closing a paused branch (includes READY). */
    private static final Set<OrderStatus> BRANCH_CLOSE_CANCELLABLE = EnumSet.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.PREPARING,
            OrderStatus.READY);

    @Override
    @Transactional
    public void cancelForBranchClose(Account admin, Integer orderId, String reason) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can cancel orders for branch closure");
        }
        Order order = getForBranchUser(admin, orderId);
        String why = requireReason(reason, "Please give a reason for cancelling the order");
        if (!BRANCH_CLOSE_CANCELLABLE.contains(order.getStatus())) {
            throw new BusinessException("Order " + order.getCode() + " is " + order.getStatus().getLabel()
                    + " and can no longer be cancelled");
        }
        LocalDateTime now = LocalDateTime.now();
        refundAll(order, admin, "Branch closing: " + why);
        closeOrder(order, OrderStatus.CANCELLED, "Branch closing: " + why, now);
        issueVoucher(order, VoucherPurpose.CANCEL_COMPENSATION,
                "Sorry, order " + order.getCode() + " was cancelled because the branch is closing");
    }

    /**
     * Staff / manager moves an order one step forward (BR17). Bulk approval and cancelling
     * have their own rules, so those targets are sent to approveBulk / rejectBulk / cancelByStore.
     */
    @Override
    @Transactional
    public void changeStatus(Account user, Integer orderId, OrderStatus target, String reason) {
        if (target == null) {
            throw new BusinessException("Please choose the new status");
        }
        if (target == OrderStatus.CANCELLED) {
            cancelByStore(user, orderId, reason);
            return;
        }
        Order order = getForBranchUser(user, orderId);
        OrderStatus current = order.getStatus();
        if (target == OrderStatus.EXPIRED) {
            throw new BusinessException("Orders expire automatically when they are not paid in time");
        }
        if (target == OrderStatus.DELIVERY_FAILED) {
            throw new BusinessException("Please choose why the delivery failed");
        }
        if (!order.canMoveTo(target)) {
            throw new BusinessException("Order " + order.getCode() + " cannot move from "
                    + current.getLabel() + " to " + target.getLabel());
        }
        if (order.isBulk() && current == OrderStatus.AWAITING_APPROVAL) {
            throw new BusinessException("Bulk orders are approved or rejected by the branch manager");
        }

        LocalDateTime now = LocalDateTime.now();
        assignStaff(order, user);
        switch (target) {
            case CONFIRMED, PREPARING -> order.setStatus(target);
            case READY -> {
                order.setStatus(OrderStatus.READY);
                order.setReadyAt(now);
            }
            case COMPLETED, DELIVERED -> {
                requireFullyPaid(order, target == OrderStatus.DELIVERED ? "marked as delivered" : "completed");
                order.setStatus(target);
                order.setCompletedAt(now);
                if (target == OrderStatus.DELIVERED) {
                    order.setDeliveredAt(now);
                }
                Account owner = order.getCustomer();
                if (!owner.isWalkInGuest()) {
                    owner.setCompletedOrders(owner.getCompletedOrders() + 1);
                }
                if (order.isPreOrder()) {
                    issueVoucher(order, VoucherPurpose.PRE_ORDER, "Thanks for pre-ordering " + order.getCode());
                }
            }
            case OUT_FOR_DELIVERY -> {
                // The shipper only leaves with an order that is fully paid (delivery orders are prepaid by QR).
                requireFullyPaid(order, "sent out for delivery");
                order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
                order.setOutForDeliveryAt(now);
            }
            case NO_SHOW -> {
                order.setStatus(OrderStatus.NO_SHOW);
                order.setStatusReason(reason == null || reason.isBlank() ? "Customer did not pick up the order" : reason.trim());
                paymentService.cancelPending(order); // money already paid (deposit) is kept
                Account owner = order.getCustomer();
                // The shared walk-in account is never struck or locked: each guest is a different person.
                if (!owner.isWalkInGuest()) {
                    owner.setNoShowCount(owner.getNoShowCount() + 1);
                    if (owner.getNoShowCount() >= settings.getNoShowLockThreshold()) {
                        owner.setStatus(AccountStatus.LOCKED);
                    }
                }
            }
            case REJECTED -> {
                String why = requireReason(reason, "Please give a reason for rejecting the order");
                refundAll(order, user, "Rejected: " + why);
                closeOrder(order, OrderStatus.REJECTED, "Rejected: " + why, now);
                if (!RejectReason.isSuspectedFakeReason(why)) {
                    issueVoucher(order, VoucherPurpose.CANCEL_COMPENSATION,
                            "Sorry, order " + order.getCode() + " was rejected: " + why);
                }
            }
            default -> throw new BusinessException("Order cannot be moved to " + target.getLabel());
        }
        orderRepository.save(order);
    }

    /**
     * The shipper could not hand the order over. Whose fault it is decides the refund:
     * store -> everything back + compensation voucher; customer -> the food is refunded,
     * the delivery fee is kept and it counts as a no-show.
     */
    @Override
    @Transactional
    public void failDelivery(Account user, Integer orderId, DeliveryFailReason reason, String detail) {
        Order order = getForBranchUser(user, orderId);
        if (!order.canMoveTo(OrderStatus.DELIVERY_FAILED)) {
            throw new BusinessException("Order " + order.getCode() + " is " + order.getStatus().getLabel()
                    + ", only an order out for delivery can fail");
        }
        if (reason == null) {
            throw new BusinessException("Please choose why the delivery failed");
        }
        String why = requireReason(detail, "Please describe what happened with the delivery");
        String text = "Delivery failed: " + reason.getLabel() + " – " + why;
        LocalDateTime now = LocalDateTime.now();
        assignStaff(order, user);

        if (reason.isStoreFault()) {
            refundAll(order, user, text);
            closeOrder(order, OrderStatus.DELIVERY_FAILED, text, now);
            issueVoucher(order, VoucherPurpose.CANCEL_COMPENSATION, "Sorry, order " + order.getCode() + " could not be delivered");
            return;
        }

        // Customer side: refund the food, keep the delivery fee; the voucher stays used (like a no-show).
        paymentService.cancelPending(order);
        BigDecimal paid = order.getPaidAmount().max(BigDecimal.ZERO);
        BigDecimal refund = paid.subtract(order.getDeliveryFee()).max(BigDecimal.ZERO);
        order.setStatus(OrderStatus.DELIVERY_FAILED);
        order.setStatusReason(text.length() > 500 ? text.substring(0, 500) : text);
        order.setCancelledAt(now);
        order.setPaymentDeadline(null);
        Account owner = order.getCustomer();
        if (!owner.isWalkInGuest()) {
            owner.setNoShowCount(owner.getNoShowCount() + 1);
            if (owner.getNoShowCount() >= settings.getNoShowLockThreshold()) {
                owner.setStatus(AccountStatus.LOCKED);
            }
        }
        orderRepository.save(order);
        if (refund.signum() > 0) {
            paymentService.requestRefund(order, user, refund, text + " (delivery fee kept)");
        } else {
            paymentService.recalculate(order);
        }
    }

    /** Manager approves a bulk order once the deposit is paid (F-BM04). */
    @Override
    @Transactional
    public void approveBulk(Account manager, Integer orderId) {
        Order order = getBulkAwaiting(manager, orderId);
        if (order.getPaymentStatus() != OrderPaymentStatus.DEPOSIT_PAID
                && order.getPaymentStatus() != OrderPaymentStatus.PAID) {
            throw new BusinessException("The deposit of order " + order.getCode() + " has not been paid yet");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatusReason(null);
        orderRepository.save(order);
    }

    /** Manager rejects a bulk order: the deposit is refunded and the customer gets a voucher. */
    @Override
    @Transactional
    public void rejectBulk(Account manager, Integer orderId, String reason) {
        Order order = getBulkAwaiting(manager, orderId);
        String why = requireReason(reason, "Please give a reason for rejecting the bulk order");
        LocalDateTime now = LocalDateTime.now();
        refundAll(order, manager, "Bulk order rejected: " + why);
        closeOrder(order, OrderStatus.REJECTED, "Bulk order rejected: " + why, now);
        issueVoucher(order, VoucherPurpose.CANCEL_COMPENSATION, "Sorry, bulk order " + order.getCode() + " was rejected");
    }

    // ------------------------------------------------------------------ A5: scheduled jobs

    /** S4: unpaid online orders past their payment deadline become EXPIRED. Called by the scheduler (V11). */
    @Override
    @Transactional
    public int expireUnpaidOrders() {
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (Order order : orderRepository.findExpiredUnpaid(now)) {
            paymentService.cancelPending(order);
            closeOrder(order, OrderStatus.EXPIRED, "Payment was not received in time", now);
            count++;
        }
        return count;
    }

    /**
     * BR30: one LATE_COMPENSATION voucher per order that is not ready by promised time + grace minutes.
     * An order is marked only when the voucher was really issued, so it is retried if no template exists yet.
     */
    @Override
    @Transactional
    public int compensateLateOrders() {
        if (voucherServiceProvider.getIfAvailable() == null) {
            return 0;
        }
        LocalDateTime limit = LocalDateTime.now().minusMinutes(settings.getLateGraceMinutes());
        int count = 0;
        for (Order order : orderRepository.findLateNotCompensated(limit)) {
            if (order.isWalkIn()) {
                order.setLateCompensated(true); // walk-in guests have no voucher wallet
                continue;
            }
            if (issueVoucher(order, VoucherPurpose.LATE_COMPENSATION, "Sorry, order " + order.getCode() + " was late")) {
                order.setLateCompensated(true);
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ helpers

    /** Money the shop keeps when the customer cancels now (BR31): the deposit when it is too close to pickup. */
    private BigDecimal keptOnCustomerCancel(Order order, LocalDateTime now) {
        boolean freeCancel = !now.isAfter(order.getPromisedAt().minusHours(settings.getFreeCancelHours()));
        if (freeCancel) {
            return BigDecimal.ZERO;
        }
        return order.getDepositRequired().min(order.getPaidAmount().max(BigDecimal.ZERO));
    }

    /** Cancels pending payments and asks a refund of everything already paid. */
    private void refundAll(Order order, Account by, String reason) {
        paymentService.cancelPending(order);
        BigDecimal paid = order.getPaidAmount();
        if (paid.signum() > 0) {
            paymentService.requestRefund(order, by, paid, reason);
        }
    }

    /** Final status of an order that will not be picked up; the voucher goes back to the customer. */
    private void closeOrder(Order order, OrderStatus status, String reason, LocalDateTime now) {
        order.setStatus(status);
        order.setStatusReason(reason.length() > 500 ? reason.substring(0, 500) : reason);
        order.setCancelledAt(now);
        order.setPaymentDeadline(null);
        if (order.getVoucher() != null) {
            VoucherService voucherService = voucherServiceProvider.getIfAvailable();
            if (voucherService != null) {
                voucherService.release(order);
            }
        }
        orderRepository.save(order);
    }

    /** Issues the automatic voucher of the purpose. Returns false when vouchers are not available or no template is active. */
    private boolean issueVoucher(Order order, VoucherPurpose purpose, String note) {
        if (order.isWalkIn()) {
            return false; // the shared walk-in account has no real owner to use a voucher
        }
        VoucherService voucherService = voucherServiceProvider.getIfAvailable();
        if (voucherService == null) {
            log.info("Voucher service not available: {} voucher for order {} skipped", purpose, order.getOrderId());
            return false;
        }
        return voucherService.issueAutomatic(order.getCustomer(), purpose, order, note) != null;
    }

    private Order getBulkAwaiting(Account manager, Integer orderId) {
        if (manager == null || (manager.getRole() != Role.MANAGER && manager.getRole() != Role.ADMIN)) {
            throw new BusinessException("Only the branch manager can approve or reject bulk orders");
        }
        Order order = getForBranchUser(manager, orderId);
        if (!order.isBulk() || order.getStatus() != OrderStatus.AWAITING_APPROVAL) {
            throw new BusinessException("Order " + order.getCode() + " is not a bulk order waiting for approval");
        }
        return order;
    }

    /** The staff member or manager who handled the order last. */
    private static void assignStaff(Order order, Account user) {
        if (user != null && (user.getRole() == Role.STAFF || user.getRole() == Role.MANAGER)) {
            order.setStaff(user);
        }
    }

    private static void requireFullyPaid(Order order, String action) {
        if (order.getPaymentStatus() != OrderPaymentStatus.PAID || order.getRemainingAmount().signum() > 0) {
            throw new BusinessException("Order " + order.getCode() + " cannot be " + action + " until payment is fully paid"
                    + (order.getRemainingAmount().signum() > 0
                    ? " (remaining: " + order.getRemainingAmount().toPlainString() + " VND)"
                    : ""));
        }
    }

    private static String requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(message);
        }
        return reason.trim();
    }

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

    private static List<Order> loadAll(List<Order> orders) {
        orders.forEach(OrderServiceImpl::loadLines);
        return orders;
    }
}
