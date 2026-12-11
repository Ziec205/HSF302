package com.morningleaf.mvc.controller.customer;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.SlotView;
import com.morningleaf.mvc.dto.order.Cart;
import com.morningleaf.mvc.dto.order.CartView;
import com.morningleaf.mvc.dto.order.CheckoutDTO;
import com.morningleaf.mvc.dto.voucher.CheckoutVoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.order.CartService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.WebUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A6: checkout page - pickup day, slot, payment method, voucher and note (Business Plan 9.4 D, BR29, BR33). */
@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    /** One-time token of the checkout form, so a double click creates one order only. */
    private static final String TOKEN_KEY = "CHECKOUT_TOKEN";
    /** "token:orderId" of the last successful checkout, to send a repeated submit to that order. */
    private static final String LAST_KEY = "CHECKOUT_LAST";
    /** Session attribute storing order IDs placed by a non-registered guest in this browser session. */
    public static final String GUEST_ORDERS_KEY = "GUEST_ORDER_IDS";

    private final CartService cartService;
    private final OrderService orderService;
    private final SlotService slotService;
    private final BranchService branchService;
    private final AppSettings settings;
    private final ObjectProvider<VoucherService> voucherServiceProvider;

    public CheckoutController(CartService cartService, OrderService orderService, SlotService slotService,
                              BranchService branchService, AppSettings settings,
                              ObjectProvider<VoucherService> voucherServiceProvider) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.slotService = slotService;
        this.branchService = branchService;
        this.settings = settings;
        this.voucherServiceProvider = voucherServiceProvider;
    }

    @GetMapping
    public String page(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate pickupDate,
                       @RequestParam(required = false) Integer slotId,
                       @RequestParam(required = false) PaymentMethod paymentMethod,
                       @RequestParam(required = false) String voucher,
                       @RequestParam(required = false) String note,
                       @RequestParam(required = false) String guestName,
                       @RequestParam(required = false) String guestPhone,
                       @ModelAttribute("currentUser") Account customer,
                       HttpSession session, Model model, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        if (cart.isEmpty() || cart.getBranchId() == null) {
            redirect.addFlashAttribute("error", "Your cart is empty. Add something before checkout.");
            return "redirect:/cart";
        }
        boolean guest = (customer == null);

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<LocalDate> days = new ArrayList<>();
        for (int i = 0; i <= settings.getMaxDaysAhead(); i++) {
            days.add(today.plusDays(i));
        }
        LocalDate day = pickupDate != null && days.contains(pickupDate) ? pickupDate : today;

        Branch branch = branchService.getById(cart.getBranchId());
        CartView view = cartService.price(cart, day);
        OrderType type = cartService.classify(view);
        boolean bulk = type == OrderType.BULK;
        List<SlotView> slots = slotService.slotsFor(branch, day, view.getTotalQuantity(), type);

        // BR29: pre-order when the slot starts at least N hours from now.
        LocalDateTime preOrderFrom = now.plusHours(settings.getPreOrderMinHours());
        Map<LocalDate, Boolean> preOrderDays = new LinkedHashMap<>();
        for (LocalDate d : days) {
            preOrderDays.put(d, !LocalDateTime.of(d, branch.getOpenTime()).isBefore(preOrderFrom));
        }
        Map<Integer, Boolean> preOrderSlots = new LinkedHashMap<>();
        for (SlotView s : slots) {
            preOrderSlots.put(s.getSlot().getSlotId(), !slotService.slotStart(s.getSlot(), day).isBefore(preOrderFrom));
        }

        // Keep the chosen slot only if it can still be booked.
        Integer selectedSlot = null;
        for (SlotView s : slots) {
            if (s.isBookable() && s.getSlot().getSlotId().equals(slotId)) {
                selectedSlot = slotId;
            }
        }

        // Payment methods: cash is refused for guests, bulk orders, and customers with many no-shows (S5, 9.2).
        String cashBlockedReason = null;
        if (guest) {
            cashBlockedReason = "Sign in to pay with cash — guests pay via Bank Transfer QR";
        } else if (bulk) {
            cashBlockedReason = "Bulk orders need an online deposit";
        } else if (customer.getNoShowCount() >= settings.getNoShowPrepayThreshold()) {
            cashBlockedReason = "Please pay online because of previous no-shows";
        }
        PaymentMethod method = PaymentMethod.normalize(paymentMethod);
        if (method == null || (method == PaymentMethod.CASH && cashBlockedReason != null)) {
            method = cashBlockedReason == null ? PaymentMethod.CASH : PaymentMethod.BANK_TRANSFER;
        }

        // Voucher preview (BR33): registered customers only; checkout validates it again on the server.
        VoucherService voucherService = voucherServiceProvider.getIfAvailable();
        List<CheckoutVoucherDTO> availableVouchers = (!guest && voucherService != null)
                ? voucherService.findAvailableForCheckout(customer, branch, view.getTotal())
                : List.of();

        String voucherCode = guest || voucher == null || voucher.isBlank() ? null : voucher.trim();
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        String voucherError = null;
        if (voucherCode != null) {
            if (voucherService == null) {
                voucherError = "Vouchers are not available yet";
            } else {
                try {
                    Voucher v = voucherService.validate(customer, voucherCode, branch, view.getTotal());
                    voucherDiscount = voucherService.discountFor(v, view.getTotal());
                } catch (BusinessException ex) {
                    voucherError = ex.getMessage();
                }
            }
        }

        model.addAttribute("guest", guest);
        model.addAttribute("guestName", guestName);
        model.addAttribute("guestPhone", guestPhone);
        model.addAttribute("cart", view);
        model.addAttribute("branch", branch);
        model.addAttribute("bulk", bulk);
        model.addAttribute("days", days);
        model.addAttribute("day", day);
        model.addAttribute("today", today);
        model.addAttribute("slots", slots);
        model.addAttribute("selectedSlot", selectedSlot);
        model.addAttribute("preOrderDays", preOrderDays);
        model.addAttribute("preOrderSlots", preOrderSlots);
        model.addAttribute("preOrderPercent", settings.getPreOrderDiscountPercent());
        model.addAttribute("preOrderHours", settings.getPreOrderMinHours());
        model.addAttribute("preOrderAmount", percentOf(view.getTotal(), settings.getPreOrderDiscountPercent()));
        model.addAttribute("bulkDepositPercent", settings.getBulkDepositPercent());
        model.addAttribute("methods", PaymentMethod.availableMethods());
        model.addAttribute("method", method);
        model.addAttribute("cashBlockedReason", cashBlockedReason);
        model.addAttribute("newCustomer", !guest && customer.getCompletedOrders() == 0);
        model.addAttribute("cashLimit", settings.getNewCustomerCashLimit());
        model.addAttribute("voucherCode", voucherCode);
        model.addAttribute("voucherDiscount", voucherDiscount);
        model.addAttribute("voucherError", voucherError);
        model.addAttribute("availableVouchers", availableVouchers);
        model.addAttribute("note", note);
        model.addAttribute("checkoutToken", newToken(session));
        return "customer/cart/checkout";
    }

    @PostMapping
    public String place(@Valid @ModelAttribute("checkoutForm") CheckoutDTO form, BindingResult binding,
                        @ModelAttribute("currentUser") Account customer,
                        HttpSession session, RedirectAttributes redirect) {
        // One-time token: only the first submit of this form goes through.
        synchronized (WebUtils.getSessionMutex(session)) {
            Object expected = session.getAttribute(TOKEN_KEY);
            if (form.getCheckoutToken() == null || !form.getCheckoutToken().equals(expected)) {
                return repeatedSubmit(form.getCheckoutToken(), session, redirect);
            }
            session.removeAttribute(TOKEN_KEY);
        }

        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return backToForm(form, redirect);
        }

        Cart cart = getCart(session);
        form.setPaymentMethod(PaymentMethod.normalize(form.getPaymentMethod()));
        Order order;
        try {
            order = orderService.checkout(customer, cart, form);
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return backToForm(form, redirect);
        }

        if (customer == null) {
            rememberGuestOrder(session, order.getOrderId());
        }
        session.setAttribute(LAST_KEY, form.getCheckoutToken() + ":" + order.getOrderId());
        cart.clear();

        boolean payOnline = order.getPayments().stream().anyMatch(p -> p.getStatus() == PaymentStatus.PENDING
                && p.getPaymentType() != PaymentType.REFUND);
        if (payOnline) {
            redirect.addFlashAttribute("success", "Order " + order.getCode() + " is placed. Please complete the QR payment.");
            return "redirect:/payment/" + order.getOrderId();
        }
        redirect.addFlashAttribute("success", order.isBulk()
                ? "Bulk order " + order.getCode() + " is placed and waits for manager approval."
                : "Order " + order.getCode() + " is placed. Pay at the counter when you pick it up.");
        return "redirect:/orders/" + order.getOrderId();
    }

    // ------------------------------------------------------------------ helpers

    private String repeatedSubmit(String token, HttpSession session, RedirectAttributes redirect) {
        Object last = session.getAttribute(LAST_KEY);
        if (token != null && last instanceof String s && s.startsWith(token + ":")) {
            redirect.addFlashAttribute("info", "This order was already placed.");
            return "redirect:/orders/" + s.substring(token.length() + 1);
        }
        redirect.addFlashAttribute("info", "Your order is being placed or the page has expired. Please check My Orders.");
        return "redirect:/orders";
    }

    private static String backToForm(CheckoutDTO form, RedirectAttributes redirect) {
        // Plain strings: a LocalDate would be formatted with the locale (e.g. 12/8/26) and the GET could not read it back.
        if (form.getPickupDate() != null) {
            redirect.addAttribute("pickupDate", form.getPickupDate().toString());
        }
        if (form.getSlotId() != null) {
            redirect.addAttribute("slotId", form.getSlotId().toString());
        }
        if (form.getPaymentMethod() != null) {
            redirect.addAttribute("paymentMethod", form.getPaymentMethod().name());
        }
        if (form.getVoucherCode() != null) {
            redirect.addAttribute("voucher", form.getVoucherCode());
        }
        if (form.getNote() != null && !form.getNote().isBlank()) {
            redirect.addAttribute("note", form.getNote());
        }
        if (form.getGuestName() != null && !form.getGuestName().isBlank()) {
            redirect.addAttribute("guestName", form.getGuestName());
        }
        if (form.getGuestPhone() != null && !form.getGuestPhone().isBlank()) {
            redirect.addAttribute("guestPhone", form.getGuestPhone());
        }
        return "redirect:/checkout";
    }

    @SuppressWarnings("unchecked")
    private static void rememberGuestOrder(HttpSession session, Integer orderId) {
        if (orderId == null) {
            return;
        }
        Object existing = session.getAttribute(GUEST_ORDERS_KEY);
        Set<Integer> ids = existing instanceof Set<?> set ? (Set<Integer>) set : new HashSet<>();
        ids.add(orderId);
        session.setAttribute(GUEST_ORDERS_KEY, ids);
    }

    public static boolean isGuestOrderOwner(HttpSession session, Integer orderId) {
        if (session == null || orderId == null) {
            return false;
        }
        Object existing = session.getAttribute(GUEST_ORDERS_KEY);
        return existing instanceof Set<?> set && set.contains(orderId);
    }

    private static String newToken(HttpSession session) {
        String token = UUID.randomUUID().toString();
        session.setAttribute(TOKEN_KEY, token);
        return token;
    }

    private static BigDecimal percentOf(BigDecimal amount, int percent) {
        return amount.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    private static Cart getCart(HttpSession session) {
        Object saved = session.getAttribute(Cart.SESSION_KEY);
        if (saved instanceof Cart cart) {
            return cart;
        }
        Cart cart = new Cart();
        session.setAttribute(Cart.SESSION_KEY, cart);
        return cart;
    }
}
