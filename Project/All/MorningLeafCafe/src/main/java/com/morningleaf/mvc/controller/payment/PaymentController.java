package com.morningleaf.mvc.controller.payment;

import com.morningleaf.mvc.config.PayOSConfig;
import com.morningleaf.mvc.controller.customer.cart.CheckoutController;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.payment.PaymentService;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * V15: QR Payment page (payment step of one order) with PayOS (BR20-BR22, S4). View: payment/checkout.html.
 * The customer scans the VietQR or opens PayOS checkout; the page polls the status and PayOS also calls the webhook.
 */
@Controller
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentService paymentService;
    private final PayOSConfig payOSConfig;
    private final AccountService accountService;

    public PaymentController(PaymentService paymentService, PayOSConfig payOSConfig, AccountService accountService) {
        this.paymentService = paymentService;
        this.payOSConfig = payOSConfig;
        this.accountService = accountService;
    }

    @GetMapping("/{orderId}")
    public String page(@PathVariable Integer orderId, @ModelAttribute("currentUser") Account customer,
                       HttpSession session, Model model) {
        Account payer = resolvePayer(customer, orderId, session);
        Order order = paymentService.getOrderForPayment(payer, orderId);
        Payment payment = paymentService.pendingPayment(order);
        if (payment != null && payment.getPaymentMethod() != PaymentMethod.CASH && payOSConfig.isConfigured()) {
            try {
                payment = paymentService.preparePayOSLink(payer, orderId);
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("order", order);
        model.addAttribute("payment", payment);
        model.addAttribute("payosReady", payOSConfig.isConfigured());
        model.addAttribute("paid", payment == null);
        return "payment/checkout";
    }

    /** Polled by the page every few seconds. */
    @GetMapping("/{orderId}/status")
    @ResponseBody
    public Map<String, Object> status(@PathVariable Integer orderId, @ModelAttribute("currentUser") Account customer,
                                      HttpSession session) {
        Account payer = resolvePayer(customer, orderId, session);
        paymentService.getOrderForPayment(payer, orderId); // ownership check
        return Map.of("paid", paymentService.syncWithPayOS(orderId));
    }

    /** PayOS sends the customer back here after paying. */
    @GetMapping("/{orderId}/return")
    public String returned(@PathVariable Integer orderId, @ModelAttribute("currentUser") Account customer,
                           HttpSession session, RedirectAttributes ra) {
        Account payer = resolvePayer(customer, orderId, session);
        paymentService.getOrderForPayment(payer, orderId);
        if (paymentService.syncWithPayOS(orderId)) {
            ra.addFlashAttribute("success", "Đã nhận thanh toán. Cảm ơn bạn!");
        } else {
            ra.addFlashAttribute("info", "Hệ thống vẫn đang chờ ngân hàng xác nhận thanh toán của bạn.");
        }
        return "redirect:/payment/" + orderId;
    }

    /** PayOS sends the customer back here when they cancel on the checkout page. */
    @GetMapping("/{orderId}/cancel")
    public String cancelled(@PathVariable Integer orderId, @ModelAttribute("currentUser") Account customer,
                            HttpSession session, RedirectAttributes ra) {
        Account payer = resolvePayer(customer, orderId, session);
        paymentService.cancelPayOSLink(payer, orderId);
        ra.addFlashAttribute("info", "Đã hủy thanh toán. Bạn có thể thử lại trước khi hết hạn.");
        return "redirect:/payment/" + orderId;
    }

    private Account resolvePayer(Account currentUser, Integer orderId, HttpSession session) {
        if (currentUser != null) {
            return currentUser;
        }
        if (CheckoutController.isGuestOrderOwner(session, orderId)) {
            return accountService.getOrCreateWalkInCustomer();
        }
        throw new NotFoundException("Không tìm thấy đơn hàng");
    }

    /** PayOS webhook (server to server). Always answers 200 so PayOS does not retry forever. */
    @PostMapping("/payos/webhook")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> webhook(@RequestBody Map<String, Object> body) {
        try {
            paymentService.handlePayOSWebhook(body);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (BusinessException ex) {
            return ResponseEntity.ok(Map.of("success", false, "message", ex.getMessage()));
        }
    }
}
