package com.morningleaf.mvc.controller.staff.order;

import com.morningleaf.mvc.dto.account.response.CustomerLookupDTO;
import com.morningleaf.mvc.dto.branch.response.SlotView;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.dto.order.request.StaffCreateOrderDTO;
import com.morningleaf.mvc.dto.order.response.StaffOrderViewDTO;
import com.morningleaf.mvc.dto.payment.response.RefundViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.DeliveryFailReason;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.RejectReason;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.order.PackingService;
import com.morningleaf.mvc.service.payment.PaymentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** F3 & F4: Staff order queue, order detail, counter payment collection, transfer verification, and refunds. */
@Controller
@RequestMapping("/staff")
public class StaffController {

    private final AccountService accountService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final BranchMenuService branchMenuService;
    private final SlotService slotService;
    private final PackingService packingService;

    public StaffController(AccountService accountService,
                           OrderService orderService,
                           PaymentService paymentService,
                           BranchMenuService branchMenuService,
                           SlotService slotService,
                           PackingService packingService) {
        this.accountService = accountService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.branchMenuService = branchMenuService;
        this.slotService = slotService;
        this.packingService = packingService;
    }

    @GetMapping
    public String queue(
            @RequestParam(name = "day", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "status", required = false) OrderStatus status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Principal principal,
            Model model) {
        Account user = currentUser(principal);
        Branch branch = user.getBranch();
        int safeSize = Math.max(5, Math.min(size, 50));

        model.addAttribute("day", day);
        model.addAttribute("dayIso", day != null ? day.toString() : null);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("todayIso", LocalDate.now().toString());
        model.addAttribute("q", query == null ? "" : query.trim());
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("noBranch", branch == null);
        model.addAttribute("branchName", branch != null ? branch.getBranchName() : null);

        if (branch == null) {
            model.addAttribute("orders", List.of());
            model.addAttribute("groupedOrders", Map.of());
            model.addAttribute("totalOrders", 0);
            model.addAttribute("lateCount", 0);
            model.addAttribute("currentPage", 0);
            model.addAttribute("totalPages", 1);
            model.addAttribute("pageSize", safeSize);
            model.addAttribute("hasPrev", false);
            model.addAttribute("hasNext", false);
            model.addAttribute("pageStart", 0);
            model.addAttribute("pageEnd", 0);
            return "staff/queue";
        }

        List<Order> rawOrders = day != null
                ? orderService.findQueue(branch, day)
                : orderService.findByBranch(branch);

        String normalizedQ = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<StaffOrderViewDTO> filtered = rawOrders.stream()
                .map(o -> StaffOrderViewDTO.toDto(o, orderService.isLate(o)))
                .filter(dto -> status == null || dto.getStatus() == status)
                .filter(dto -> matchesQuery(dto, normalizedQ))
                .toList();

        long lateCount = filtered.stream().filter(StaffOrderViewDTO::isLate).count();
        int totalOrders = filtered.size();
        int totalPages = totalOrders == 0 ? 1 : (int) Math.ceil((double) totalOrders / safeSize);
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));
        int fromIndex = currentPage * safeSize;
        int toIndex = Math.min(fromIndex + safeSize, totalOrders);
        List<StaffOrderViewDTO> pageOrders = fromIndex < totalOrders
                ? filtered.subList(fromIndex, toIndex)
                : List.of();

        Map<String, List<StaffOrderViewDTO>> grouped = new LinkedHashMap<>();
        if (day != null) {
            for (StaffOrderViewDTO dto : pageOrders) {
                grouped.computeIfAbsent(dto.getSlotTimeRange(), k -> new ArrayList<>()).add(dto);
            }
        }

        model.addAttribute("orders", pageOrders);
        model.addAttribute("groupedOrders", grouped);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("lateCount", lateCount);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageSize", safeSize);
        model.addAttribute("hasPrev", currentPage > 0);
        model.addAttribute("hasNext", currentPage + 1 < totalPages);
        model.addAttribute("pageStart", totalOrders == 0 ? 0 : fromIndex + 1);
        model.addAttribute("pageEnd", toIndex);
        return "staff/queue";
    }

    @GetMapping("/orders/new")
    public String newOrderForm(
            @RequestParam(name = "day", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
            Principal principal,
            Model model) {
        Account user = currentUser(principal);
        Branch branch = user.getBranch();
        LocalDate targetDay = day != null ? day : LocalDate.now();

        StaffCreateOrderDTO form = new StaffCreateOrderDTO();
        form.setPickupDate(targetDay);

        populateCreateOrderModel(model, branch, targetDay, form);
        return "staff/order-create";
    }

    @GetMapping("/customers/search")
    @ResponseBody
    public List<CustomerLookupDTO> searchCustomersByPhone(@RequestParam(name = "phone", defaultValue = "") String phone) {
        return accountService.searchActiveCustomersByPhone(phone);
    }

    @PostMapping("/orders/new")
    public String createOrder(
            @Valid @ModelAttribute("form") StaffCreateOrderDTO form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        Branch branch = user.getBranch();
        LocalDate targetDay = form.getPickupDate() != null ? form.getPickupDate() : LocalDate.now();

        if (bindingResult.hasErrors()) {
            populateCreateOrderModel(model, branch, targetDay, form);
            return "staff/order-create";
        }
        try {
            Order created = orderService.createByStaff(user, form);
            ra.addFlashAttribute("success", "Đơn " + created.getCode() + " đã được tạo.");
            return "redirect:/staff/orders/" + created.getOrderId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            populateCreateOrderModel(model, branch, targetDay, form);
            return "staff/order-create";
        }
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Integer id, Principal principal, Model model) {
        Account user = currentUser(principal);
        Order order = orderService.getForBranchUser(user, id);
        model.addAttribute("order", StaffOrderViewDTO.toDto(order, orderService.isLate(order)));
        // "Mark ready" stays off until the kitchen has made every dish of the order.
        model.addAttribute("kitchenReady", order.getStatus() != OrderStatus.PREPARING
                || packingService.isReadyToPack(order.getBranch(), id));
        model.addAttribute("paymentMethods", PaymentMethod.availableMethods());
        model.addAttribute("failReasons", DeliveryFailReason.values());
        model.addAttribute("rejectReasons", RejectReason.values());
        return "staff/order";
    }

    /** Printable invoice of an order of the staff member's branch, the same page the customer sees. */
    @GetMapping("/orders/{id}/invoice")
    public String invoice(@PathVariable Integer id, Principal principal, Model model) {
        model.addAttribute("order", orderService.getForBranchUser(currentUser(principal), id));
        model.addAttribute("backUrl", "/staff/orders/" + id);
        return "order/invoice";
    }

    @PostMapping("/orders/{id}/status")
    public String changeStatus(
            @PathVariable Integer id,
            @RequestParam("target") OrderStatus target,
            @RequestParam(name = "rejectReasonCode", required = false) RejectReason rejectReasonCode,
            @RequestParam(name = "reason", required = false) String reason,
            @RequestParam(name = "back", defaultValue = "detail") String back,
            @RequestParam(name = "day", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
            @RequestParam(name = "page", required = false) Integer page,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        String effectiveReason = reason;
        if (target == OrderStatus.REJECTED && rejectReasonCode != null) {
            if (rejectReasonCode == RejectReason.OTHER && (reason == null || reason.isBlank())) {
                throw new BusinessException("Please enter a note when choosing 'Khác'");
            }
            effectiveReason = rejectReasonCode.format(reason);
        }
        // An order can be ready only when the kitchen has made all its dishes (packing page, order page and queue alike).
        if (target == OrderStatus.READY
                && user.getBranch() != null && !packingService.isReadyToPack(user.getBranch(), id)) {
            throw new BusinessException("Bếp chưa làm đủ món cho đơn #" + id + ", chưa thể chuyển sang \"Đã sẵn sàng\".");
        }
        orderService.changeStatus(user, id, target, effectiveReason);
        ra.addFlashAttribute("success", "Đơn #" + id + " đã chuyển sang \"" + target.getLabel() + "\".");
        if ("queue".equalsIgnoreCase(back)) {
            if (day != null) {
                ra.addAttribute("day", day.toString());
            }
            if (page != null && page > 0) {
                ra.addAttribute("page", page);
            }
            return "redirect:/staff";
        }
        if ("packing".equalsIgnoreCase(back)) {
            return "redirect:/staff/packing";
        }
        return "redirect:/staff/orders/" + id;
    }

    /** The shipper could not hand the order over: a reason category and a description are required. */
    @PostMapping("/orders/{id}/delivery-failed")
    public String deliveryFailed(
            @PathVariable Integer id,
            @RequestParam(name = "failReason", required = false) DeliveryFailReason failReason,
            @RequestParam(name = "detail", required = false) String detail,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        orderService.failDelivery(user, id, failReason, detail);
        ra.addFlashAttribute("success", "Đơn #" + id + " đã được ghi nhận giao thất bại."
                + (failReason != null && failReason.isStoreFault()
                ? " Đã hoàn tiền toàn bộ và tặng voucher."
                : " Hoàn tiền món, giữ lại phí giao hàng."));
        return "redirect:/staff/orders/" + id;
    }

    @PostMapping("/orders/{id}/cancel-store")
    public String cancelByStore(
            @PathVariable Integer id,
            @RequestParam("reason") String reason,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        orderService.cancelByStore(user, id, reason);
        ra.addFlashAttribute("success", "Đơn #" + id + " đã bị quán hủy. Đã xử lý hoàn tiền và tặng voucher.");
        return "redirect:/staff/orders/" + id;
    }

    @PostMapping("/orders/{id}/collect")
    public String collectAtCounter(
            @PathVariable Integer id,
            @RequestParam("method") PaymentMethod method,
            @RequestParam(name = "transactionCode", required = false) String transactionCode,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        paymentService.recordCounterPayment(user, id, method, transactionCode);
        ra.addFlashAttribute("success", "Đã ghi nhận thanh toán tại quầy (" + (method == PaymentMethod.CASH ? "tiền mặt" : "chuyển khoản") + ").");
        return "redirect:/staff/orders/" + id;
    }

    @PostMapping("/payments/{paymentId}/confirm")
    public String confirmTransfer(
            @PathVariable Integer paymentId,
            @RequestParam("orderId") Integer orderId,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        paymentService.confirmPayment(user, paymentId);
        ra.addFlashAttribute("success", "Đã xác nhận chuyển khoản.");
        return "redirect:/staff/orders/" + orderId;
    }

    @PostMapping("/payments/{paymentId}/reject")
    public String rejectTransfer(
            @PathVariable Integer paymentId,
            @RequestParam("orderId") Integer orderId,
            @RequestParam("reason") String reason,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        paymentService.rejectPayment(user, paymentId, reason);
        ra.addFlashAttribute("success", "Đã từ chối khoản chuyển khoản.");
        return "redirect:/staff/orders/" + orderId;
    }

    @GetMapping("/refunds")
    public String refunds(Principal principal, Model model) {
        Account user = currentUser(principal);
        Branch branch = user.getBranch();
        model.addAttribute("noBranch", branch == null);
        model.addAttribute("branchName", branch != null ? branch.getBranchName() : null);
        if (branch == null) {
            model.addAttribute("refunds", List.of());
            return "staff/refunds";
        }
        List<RefundViewDTO> refunds = paymentService.findPendingRefunds(branch).stream()
                .map(RefundViewDTO::toDto)
                .toList();
        model.addAttribute("refunds", refunds);
        return "staff/refunds";
    }

    @PostMapping("/refunds/{paymentId}/complete")
    public String completeRefund(
            @PathVariable Integer paymentId,
            @RequestParam(name = "refundMethod", defaultValue = "CASH") String refundMethod,
            @RequestParam(name = "transactionCode", required = false) String transactionCode,
            Principal principal,
            RedirectAttributes ra) {
        Account user = currentUser(principal);
        String code = "CASH".equalsIgnoreCase(refundMethod)
                ? "CASH"
                : (transactionCode == null ? "" : transactionCode.trim());
        paymentService.completeRefund(user, paymentId, code);
        ra.addFlashAttribute("success", "Khoản hoàn tiền #" + paymentId + " đã hoàn tất.");
        return "redirect:/staff/refunds";
    }

    private boolean matchesQuery(StaffOrderViewDTO dto, String normalizedQ) {
        if (normalizedQ.isEmpty()) {
            return true;
        }
        String code = dto.getCode() == null ? "" : dto.getCode().toLowerCase(Locale.ROOT);
        String phone = dto.getCustomerPhone() == null ? "" : dto.getCustomerPhone().toLowerCase(Locale.ROOT);
        String name = dto.getCustomerName() == null ? "" : dto.getCustomerName().toLowerCase(Locale.ROOT);
        return code.contains(normalizedQ) || phone.contains(normalizedQ) || name.contains(normalizedQ);
    }

    private void populateCreateOrderModel(Model model, Branch branch, LocalDate day, StaffCreateOrderDTO form) {
        LocalDate today = LocalDate.now();
        LocalTime nowTime = LocalTime.now();

        model.addAttribute("form", form);
        model.addAttribute("day", day);
        model.addAttribute("dayIso", day.toString());
        model.addAttribute("todayIso", today.toString());
        model.addAttribute("tomorrowIso", today.plusDays(1).toString());
        model.addAttribute("paymentMethods", PaymentMethod.availableMethods());
        model.addAttribute("noBranch", branch == null);
        model.addAttribute("branchName", branch != null ? branch.getBranchName() : null);
        model.addAttribute("branchHours", branch != null ? branch.getHoursLabel() : null);
        model.addAttribute("branchOpen", branch != null && branch.isOpen());

        if (branch == null) {
            model.addAttribute("menuItems", List.of());
            model.addAttribute("slots", List.of());
            return;
        }

        List<MenuEntryView> menu = branchMenuService.buildMenu(branch, day).stream()
                .filter(MenuEntryView::isAvailable)
                .toList();
        List<SlotView> activeSlots = !branch.isOpen()
                ? List.of()
                : slotService.usageOn(branch, day).stream()
                        .filter(sv -> sv.getSlot() != null && sv.getSlot().isActive())
                        .filter(sv -> !sv.getSlot().getStartTime().isBefore(branch.getOpenTime())
                                && !sv.getSlot().getEndTime().isAfter(branch.getCloseTime()))
                        .filter(sv -> !day.equals(today) || sv.getSlot().getEndTime().isAfter(nowTime))
                        .toList();

        boolean selectedSlotStillValid = form.getSlotId() != null && activeSlots.stream()
                .anyMatch(sv -> sv.getSlot().getSlotId().equals(form.getSlotId()));
        if (!selectedSlotStillValid) {
            form.setSlotId(activeSlots.isEmpty() ? null : activeSlots.get(0).getSlot().getSlotId());
        }

        if (form.isRegisteredMode() && form.getCustomerId() != null) {
            try {
                model.addAttribute("selectedCustomer", CustomerLookupDTO.toDto(accountService.getById(form.getCustomerId())));
            } catch (RuntimeException ignored) {
                model.addAttribute("selectedCustomer", null);
            }
        }

        model.addAttribute("menuItems", menu);
        model.addAttribute("slots", activeSlots);
    }

    private Account currentUser(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
