package com.morningleaf.mvc.controller.customer.cart;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.response.SlotView;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.request.CheckoutDTO;
import com.morningleaf.mvc.dto.order.response.DeliveryQuote;
import com.morningleaf.mvc.dto.voucher.response.CheckoutVoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.FulfillmentType;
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
import com.morningleaf.mvc.service.order.DeliveryService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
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
    private final VoucherService voucherService;
    private final DeliveryService deliveryService;

    public CheckoutController(CartService cartService, OrderService orderService, SlotService slotService,
                              BranchService branchService, AppSettings settings,
                              VoucherService voucherService,
                              DeliveryService deliveryService) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.slotService = slotService;
        this.branchService = branchService;
        this.settings = settings;
        this.voucherService = voucherService;
        this.deliveryService = deliveryService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate pickupDate,
                       @RequestParam(required = false) Integer slotId,
                       @RequestParam(required = false) PaymentMethod paymentMethod,
                       @RequestParam(required = false) String voucher,
                       @RequestParam(required = false) String note,
                       @RequestParam(required = false) String guestName,
                       @RequestParam(required = false) String guestPhone,
                       @RequestParam(required = false) FulfillmentType fulfillment,
                       @RequestParam(required = false) String recipientName,
                       @RequestParam(required = false) String recipientPhone,
                       @RequestParam(required = false) String deliveryAddress,
                       @RequestParam(required = false) BigDecimal deliveryLat,
                       @RequestParam(required = false) BigDecimal deliveryLng,
                       @ModelAttribute("currentUser") Account customer,
                       HttpSession session, Model model, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        if (cart.isEmpty() || cart.getBranchId() == null) {
            redirect.addFlashAttribute("error", "Giỏ hàng đang trống. Hãy thêm món trước khi thanh toán.");
            return "redirect:/cart";
        }
        boolean guest = (customer == null);

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<LocalDate> days = new ArrayList<>();
        for (int i = 0; i <= settings.getMaxDaysAhead(); i++) {
            days.add(today.plusDays(i));
        }
        Branch branch = branchService.getById(cart.getBranchId());
        LocalDate day = pickupDate != null && days.contains(pickupDate) ? pickupDate : firstDayWithSlot(cart, branch, days);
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

        // Online orders are always paid by QR (cash is only for counter orders placed by staff).
        PaymentMethod method = PaymentMethod.BANK_TRANSFER;
        boolean depositOrder = bulk || settings.needsDeposit(view.getTotalQuantity());

        List<CheckoutVoucherDTO> availableVouchers = !guest
                ? voucherService.findAvailableForCheckout(customer, branch, view.getTotal(), view)
                : List.of();

        String voucherCode = guest || voucher == null || voucher.isBlank() ? null : voucher.trim();
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        String voucherError = null;
        String giftDishName = null;
        int giftQuantity = 0;
        BigDecimal giftUnitPrice = BigDecimal.ZERO;
        BigDecimal giftLineTotal = BigDecimal.ZERO;
        if (voucherCode != null) {
            try {
                Voucher v = voucherService.validate(customer, voucherCode, branch, view.getTotal());
                if (v.isBuyXGetY()) {
                    if (!voucherService.isCartEligibleForBuyXGetY(v, view)) {
                        voucherError = "Cần mua ít nhất " + v.getBuyQuantity() + " × "
                                + v.getBuyDish().getDishName() + " để dùng voucher này";
                    } else {
                        giftDishName = v.getGiftDish().getDishName();
                        giftQuantity = v.getGiftQuantity();
                        giftUnitPrice = v.getGiftDish().getPrice();
                        giftLineTotal = voucherService.giftValueFor(v);
                        voucherDiscount = giftLineTotal;
                    }
                } else {
                    voucherDiscount = voucherService.discountFor(v, view.getTotal());
                }
            } catch (BusinessException ex) {
                voucherError = ex.getMessage();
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
        model.addAttribute("method", method);
        model.addAttribute("depositOrder", depositOrder);
        model.addAttribute("depositAmount", percentOf(view.getTotal(), settings.getBulkDepositPercent()));
        model.addAttribute("fullPrepayMaxItems", settings.getFullPrepayMaxItems());
        model.addAttribute("voucherCode", voucherCode);
        model.addAttribute("voucherDiscount", voucherDiscount);
        model.addAttribute("voucherError", voucherError);
        model.addAttribute("giftDishName", giftDishName);
        model.addAttribute("giftQuantity", giftQuantity);
        model.addAttribute("giftUnitPrice", giftUnitPrice);
        model.addAttribute("giftLineTotal", giftLineTotal);
        model.addAttribute("availableVouchers", availableVouchers);
        model.addAttribute("note", note);
        model.addAttribute("checkoutToken", newToken(session));

        // Delivery: the recipient defaults to the buyer; distance and fee come from /checkout/delivery-quote.
        boolean delivery = fulfillment == FulfillmentType.DELIVERY;
        model.addAttribute("delivery", delivery);
        model.addAttribute("branchDelivers", branch.isDelivering());
        model.addAttribute("recipientName", recipientName != null ? recipientName : (guest ? guestName : customer.getFullName()));
        model.addAttribute("recipientPhone", recipientPhone != null ? recipientPhone : (guest ? guestPhone : customer.getPhone()));
        model.addAttribute("deliveryAddress", deliveryAddress != null ? deliveryAddress : (guest ? null : customer.getAddress()));
        model.addAttribute("deliveryLat", deliveryLat);
        model.addAttribute("deliveryLng", deliveryLng);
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
            redirect.addFlashAttribute("success", "Đơn " + order.getCode() + " đã được đặt. Vui lòng thanh toán bằng mã QR.");
            return "redirect:/payment/" + order.getOrderId();
        }
        redirect.addFlashAttribute("success", order.isBulk()
                ? "Đơn số lượng lớn " + order.getCode() + " đã được đặt và đang chờ quản lý duyệt."
                : "Đơn " + order.getCode() + " đã được đặt.");
        return "redirect:/orders/" + order.getOrderId();
    }

    /**
     * Live delivery check for the point picked on the map: distance and fee from the cart branch,
     * plus the other branches that deliver there (nearest first). Checkout checks it all again.
     */
    @GetMapping("/delivery-quote")
    @ResponseBody
    public Map<String, Object> deliveryQuote(@RequestParam BigDecimal lat, @RequestParam BigDecimal lng, HttpSession session) {
        Map<String, Object> result = new LinkedHashMap<>();
        Cart cart = getCart(session);
        if (cart.getBranchId() == null) {
            result.put("error", "Giỏ hàng đang trống");
            return result;
        }
        try {
            Branch branch = branchService.getById(cart.getBranchId());
            DeliveryQuote quote = deliveryService.quote(branch, lat, lng);
            result.put("branch", quote);
            result.put("branchDelivers", branch.isDelivering());
            result.put("alternatives", deliveryService.deliveringBranches(lat, lng).stream()
                    .filter(q -> !q.getBranchId().equals(branch.getBranchId()))
                    .toList());
        } catch (BusinessException ex) {
            result.put("error", ex.getMessage());
        }
        return result;
    }

    /**
     * Out of the delivery area: move the cart to a branch that delivers there. Dishes are kept
     * (the new branch prices them again and flags what it does not sell); combos belong to one branch, so they are removed.
     */
    @PostMapping("/move-branch")
    public String moveBranch(@RequestParam Integer branchId, @ModelAttribute CheckoutDTO form,
                             HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        if (cart.isEmpty()) {
            redirect.addFlashAttribute("error", "Giỏ hàng đang trống. Hãy thêm món trước khi thanh toán.");
            return "redirect:/cart";
        }
        try {
            Branch target = branchService.getById(branchId);
            DeliveryQuote quote = deliveryService.quote(target, form.getDeliveryLat(), form.getDeliveryLng());
            if (!quote.isInRange()) {
                throw new BusinessException(target.getBranchName() + " không giao đến địa chỉ này");
            }
            boolean hadCombos = cart.getLines().removeIf(l -> l.getType() == CartLine.Type.COMBO);
            cart.setBranchId(target.getBranchId());
            if (cart.isEmpty()) {
                cart.clear();
                redirect.addFlashAttribute("info", "Giỏ hàng chỉ có combo của chi nhánh cũ. Vui lòng chọn món tại "
                        + target.getBranchName() + ".");
                return "redirect:/menu";
            }
            redirect.addFlashAttribute("success", "Đơn hàng giờ sẽ được chuẩn bị tại " + target.getBranchName()
                    + (hadCombos ? ". Combo đã bị bỏ vì mỗi chi nhánh có combo riêng." : "."));
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        form.setFulfillmentType(FulfillmentType.DELIVERY);
        return backToForm(form, redirect);
    }

    // ------------------------------------------------------------------ helpers

    /** Today when a slot can still be booked, else the next day that has one (e.g. in the evening). */
    private LocalDate firstDayWithSlot(Cart cart, Branch branch, List<LocalDate> days) {
        for (LocalDate d : days) {
            CartView view = cartService.price(cart, d);
            boolean free = slotService.slotsFor(branch, d, view.getTotalQuantity(), cartService.classify(view)).stream()
                    .anyMatch(SlotView::isBookable);
            if (free) {
                return d;
            }
        }
        return days.get(0);
    }

    private String repeatedSubmit(String token, HttpSession session, RedirectAttributes redirect) {
        Object last = session.getAttribute(LAST_KEY);
        if (token != null && last instanceof String s && s.startsWith(token + ":")) {
            redirect.addFlashAttribute("info", "Đơn này đã được đặt rồi.");
            return "redirect:/orders/" + s.substring(token.length() + 1);
        }
        redirect.addFlashAttribute("info", "Đơn đang được xử lý hoặc trang đã hết hạn. Vui lòng xem mục Đơn hàng của tôi.");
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
        if (form.isDelivery()) {
            redirect.addAttribute("fulfillment", FulfillmentType.DELIVERY.name());
        }
        if (form.getRecipientName() != null) {
            redirect.addAttribute("recipientName", form.getRecipientName());
        }
        if (form.getRecipientPhone() != null) {
            redirect.addAttribute("recipientPhone", form.getRecipientPhone());
        }
        if (form.getDeliveryAddress() != null) {
            redirect.addAttribute("deliveryAddress", form.getDeliveryAddress());
        }
        if (form.getDeliveryLat() != null && form.getDeliveryLng() != null) {
            redirect.addAttribute("deliveryLat", form.getDeliveryLat().toPlainString());
            redirect.addAttribute("deliveryLng", form.getDeliveryLng().toPlainString());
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
