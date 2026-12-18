package com.morningleaf.mvc.controller.customer.order;

import com.morningleaf.mvc.controller.customer.cart.CheckoutController;
import com.morningleaf.mvc.dto.order.response.OrderTimelineStep;
import com.morningleaf.mvc.dto.order.response.OrderTimelineStep.State;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A7: the customer's orders - list, detail with timeline, cancel (BR15, BR31, F-CU08-10). Only own orders. */
@Controller
@RequestMapping("/orders")
public class CustomerOrderController {

    private static final Set<OrderStatus> CANCELLABLE =
            EnumSet.of(OrderStatus.PENDING, OrderStatus.AWAITING_APPROVAL, OrderStatus.CONFIRMED);

    private final OrderService orderService;
    private final AccountService accountService;

    public CustomerOrderController(OrderService orderService, AccountService accountService) {
        this.orderService = orderService;
        this.accountService = accountService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "active") String tab,
                       @ModelAttribute("currentUser") Account customer, Model model) {
        List<Order> active = new ArrayList<>();
        List<Order> history = new ArrayList<>();
        Set<Integer> lateIds = new HashSet<>();
        for (Order order : orderService.findByCustomer(customer)) {
            (order.getStatus().isActive() ? active : history).add(order);
            if (order.getStatus().isActive() && orderService.isLate(order)) {
                lateIds.add(order.getOrderId());
            }
        }
        boolean showHistory = "history".equals(tab);
        model.addAttribute("tab", showHistory ? "history" : "active");
        model.addAttribute("orders", showHistory ? history : active);
        model.addAttribute("activeCount", active.size());
        model.addAttribute("historyCount", history.size());
        model.addAttribute("lateIds", lateIds);
        return "customer/order/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, @ModelAttribute("currentUser") Account customer,
                         HttpSession session, Model model) {
        boolean guest = (customer == null);
        Order order = ownOrder(id, customer, session);
        boolean cancellable = !guest && CANCELLABLE.contains(order.getStatus());
        model.addAttribute("guest", guest);
        model.addAttribute("order", order);
        model.addAttribute("late", order.getStatus().isActive() && orderService.isLate(order));
        model.addAttribute("timeline", timeline(order));
        model.addAttribute("cancellable", cancellable);
        BigDecimal refund = cancellable ? orderService.refundIfCancelledNow(order) : BigDecimal.ZERO;
        model.addAttribute("refundAmount", refund);
        model.addAttribute("depositKept", cancellable && order.getPaidAmount().subtract(refund).signum() > 0);
        // An online order still waiting for its QR Payment.
        model.addAttribute("payOnline", order.getStatus().isActive() && order.getPaymentDeadline() != null
                && order.getPaymentStatus() == OrderPaymentStatus.UNPAID
                && order.getPaymentMethod() != PaymentMethod.CASH);
        return "customer/order/detail";
    }

    /** Printable invoice of the customer's own order (a guest may open the orders placed in this browser session). */
    @GetMapping("/{id}/invoice")
    public String invoice(@PathVariable Integer id, @ModelAttribute("currentUser") Account customer,
                          HttpSession session, Model model) {
        model.addAttribute("order", ownOrder(id, customer, session));
        model.addAttribute("backUrl", "/orders/" + id);
        return "order/invoice";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Integer id, @ModelAttribute("currentUser") Account customer,
                         RedirectAttributes redirect) {
        Order order = orderService.getForCustomer(customer, id);
        BigDecimal refund = orderService.refundIfCancelledNow(order);
        orderService.cancelByCustomer(customer, id);
        redirect.addFlashAttribute("success", refund.signum() > 0
                ? "Đã hủy đơn " + order.getCode() + ". Chi nhánh đang xử lý hoàn tiền cho bạn."
                : "Đã hủy đơn " + order.getCode() + ".");
        return "redirect:/orders/" + id;
    }

    /** The order, only when it belongs to this customer, or to this guest's browser session; otherwise 404. */
    private Order ownOrder(Integer id, Account customer, HttpSession session) {
        Account viewer = customer;
        if (customer == null) {
            if (!CheckoutController.isGuestOrderOwner(session, id)) {
                throw new NotFoundException("Không tìm thấy đơn hàng");
            }
            viewer = accountService.getOrCreateWalkInCustomer();
        }
        return orderService.getForCustomer(viewer, id); // other customers' orders -> 404
    }

    /**
     * Pickup:   Placed -> Confirmed -> Preparing -> Ready -> Completed.
     * Delivery: Placed -> Confirmed -> Preparing -> Ready -> Out for delivery -> Delivered.
     * A stop step is added when the order ended early (cancelled, rejected, expired, no-show, delivery failed).
     */
    private static List<OrderTimelineStep> timeline(Order order) {
        OrderStatus status = order.getStatus();
        boolean delivery = order.isDelivery();
        List<OrderTimelineStep> steps = new ArrayList<>();
        // Index of the last normal step reached. Cancelled / rejected / expired orders keep no step history,
        // so only "placed" (or "ready" when readyAt is set) is shown before the stop step.
        int reached = switch (status) {
            case AWAITING_APPROVAL, PENDING -> 0;
            case CONFIRMED -> 1;
            case PREPARING -> 2;
            case READY, NO_SHOW -> 3;
            case COMPLETED, OUT_FOR_DELIVERY, DELIVERY_FAILED -> 4;
            case DELIVERED -> 5;
            default -> order.getReadyAt() != null ? 3 : 0;
        };
        boolean stopped = EnumSet.of(OrderStatus.CANCELLED, OrderStatus.REJECTED, OrderStatus.EXPIRED,
                OrderStatus.NO_SHOW, OrderStatus.DELIVERY_FAILED).contains(status);
        boolean finished = status == OrderStatus.COMPLETED || status == OrderStatus.DELIVERED;

        List<String[]> info = new ArrayList<>();
        info.add(new String[]{"Đã đặt hàng", status == OrderStatus.AWAITING_APPROVAL ? "Đang chờ quản lý duyệt đơn số lượng lớn của bạn." : "Đơn hàng của bạn đã được tiếp nhận.", "receipt_long"});
        info.add(new String[]{"Đã xác nhận", "Chi nhánh đã xác nhận đơn hàng của bạn.", "task_alt"});
        info.add(new String[]{"Đang chuẩn bị", "Quán đang chuẩn bị đơn hàng của bạn.", "local_cafe"});
        if (delivery) {
            info.add(new String[]{"Sẵn sàng giao", "Đã đóng gói, đang chờ shipper tại " + order.getBranch().getBranchName() + ".", "inventory_2"});
            info.add(new String[]{"Đang giao", "Đang trên đường giao đến " + order.getRecipientName() + ".", "local_shipping"});
            info.add(new String[]{"Đã giao", "Đã giao cho " + order.getRecipientName() + ". Chúc bạn ngon miệng!", "celebration"});
        } else {
            info.add(new String[]{"Sẵn sàng nhận", "Mời bạn đến quầy nhận hàng tại " + order.getBranch().getBranchName() + ".", "storefront"});
            info.add(new String[]{"Hoàn thành", "Chúc bạn ngon miệng với bữa sáng Morning Leaf!", "celebration"});
        }
        for (int i = 0; i < info.size(); i++) {
            if (stopped && i > reached) {
                break;
            }
            State state;
            if (i < reached || stopped || finished) {
                state = State.DONE;
            } else if (i == reached) {
                state = State.CURRENT;
            } else {
                state = State.TODO;
            }
            String[] step = info.get(i);
            steps.add(new OrderTimelineStep(step[0], step[1], step[2], timeOf(order, i), state));
        }
        if (stopped) {
            String reason = order.getStatusReason() != null ? order.getStatusReason() : status.getLabel();
            String icon = switch (status) {
                case NO_SHOW -> "person_off";
                case EXPIRED -> "timer_off";
                case DELIVERY_FAILED -> "wrong_location";
                default -> "cancel";
            };
            steps.add(new OrderTimelineStep(status.getLabel(), reason, icon,
                    status == OrderStatus.NO_SHOW ? null : order.getCancelledAt(), State.STOPPED));
        }
        return steps;
    }

    private static LocalDateTime timeOf(Order order, int step) {
        return switch (step) {
            case 0 -> order.getOrderDate();
            case 3 -> order.getReadyAt();
            case 4 -> order.isDelivery() ? order.getOutForDeliveryAt() : order.getCompletedAt();
            case 5 -> order.getDeliveredAt();
            default -> null;
        };
    }
}
