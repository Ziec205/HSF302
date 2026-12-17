package com.morningleaf.mvc.service.impl.payment;

import com.morningleaf.mvc.config.PayOSConfig;
import com.morningleaf.mvc.service.finance.FinanceService;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.payment.PaymentRepository;
import com.morningleaf.mvc.service.payment.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLink;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;
import vn.payos.model.v2.paymentRequests.PaymentLinkStatus;
import vn.payos.model.webhooks.WebhookData;

/** V14: payments with PayOS (VietQR) for online money-in, cash at the counter, refunds (BR19-BR26, BR31). */
@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    /** PayOS link lifetime when the order has no payment deadline. */
    private static final int DEFAULT_LINK_MINUTES = 15;

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PayOSConfig payOS;
    private final FinanceService financeService;

    public PaymentServiceImpl(PaymentRepository paymentRepository, OrderRepository orderRepository, PayOSConfig payOS,
                              FinanceService financeService) {
        this.financeService = financeService;
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.payOS = payOS;
    }

    // ------------------------------------------------------------------ customer side (PayOS)

    @Override
    @Transactional(readOnly = true)
    public Order getOrderForPayment(Account customer, Integer orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        if (!order.getCustomer().getAccountId().equals(customer.getAccountId())) {
            throw new NotFoundException("Không tìm thấy đơn hàng");
        }
        // load lazy lists while the transaction is open (the page shows items and payments)
        order.getPayments().size();
        order.getDishes().size();
        order.getCombos().size();
        return order;
    }

    @Override
    @Transactional(readOnly = true)
    public Payment pendingPayment(Order order) {
        List<Payment> pending = paymentRepository.findPendingIncoming(order);
        return pending.isEmpty() ? null : pending.get(0);
    }

    @Override
    public Payment preparePayOSLink(Account customer, Integer orderId) {
        Order order = getOrderForPayment(customer, orderId);
        Payment payment = pendingPayment(order);
        if (payment == null) {
            throw new BusinessException("Đơn này không có khoản nào cần thanh toán online.");
        }
        if (payment.getPaymentMethod() == PaymentMethod.CASH) {
            throw new BusinessException("Đơn này thanh toán tiền mặt tại quầy.");
        }
        if (order.getPaymentDeadline() != null && order.getPaymentDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Đã hết thời gian thanh toán của đơn này.");
        }
        if (payment.hasActiveLink()) {
            return payment;
        }

        LocalDateTime expires = order.getPaymentDeadline() != null
                ? order.getPaymentDeadline() : LocalDateTime.now().plusMinutes(DEFAULT_LINK_MINUTES);
        long orderCode = newOrderCode(payment);
        long amount = payment.getAmount().longValue();
        String base = payOS.getBaseUrl();

        CreatePaymentLinkRequest request = CreatePaymentLinkRequest.builder()
                .orderCode(orderCode)
                .amount(amount)
                .description(description(order, payment))
                .items(List.of(PaymentLinkItem.builder()
                        .name("Morning Leaf " + order.getCode())
                        .quantity(1)
                        .price(amount)
                        .build()))
                .buyerName(order.getDisplayCustomerName())
                .buyerEmail(order.isWalkIn() ? null : order.getCustomer().getEmail())
                .buyerPhone(order.getDisplayCustomerPhone())
                .returnUrl(base + "/payment/" + order.getOrderId() + "/return")
                .cancelUrl(base + "/payment/" + order.getOrderId() + "/cancel")
                .expiredAt(expires.atZone(ZoneId.systemDefault()).toEpochSecond())
                .build();
        try {
            CreatePaymentLinkResponse link = payOS.client().paymentRequests().create(request);
            payment.setPayosOrderCode(orderCode);
            payment.setCheckoutUrl(link.getCheckoutUrl());
            payment.setQrCode(link.getQrCode());
            payment.setLinkExpiresAt(expires);
            return paymentRepository.save(payment);
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("PayOS create link failed for order {}: {}", order.getOrderId(), ex.getMessage());
            throw new BusinessException("Chưa tạo được mã QR thanh toán. Vui lòng thử lại sau giây lát.");
        }
    }

    @Override
    public boolean syncWithPayOS(Integer orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        Payment payment = pendingPayment(order);
        if (payment == null) {
            return true;
        }
        if (payment.getPayosOrderCode() == null || !payOS.isConfigured()) {
            return false;
        }
        try {
            PaymentLink link = payOS.client().paymentRequests().get(payment.getPayosOrderCode());
            if (link.getStatus() == PaymentLinkStatus.PAID) {
                markPaid(payment, "PAYOS-" + payment.getPayosOrderCode(), null);
                return pendingPayment(order) == null;
            }
            if (link.getStatus() == PaymentLinkStatus.CANCELLED || link.getStatus() == PaymentLinkStatus.EXPIRED) {
                payment.clearLink();
                paymentRepository.save(payment);
            }
        } catch (RuntimeException ex) {
            log.warn("PayOS status check failed for order {}: {}", orderId, ex.getMessage());
        }
        return false;
    }

    @Override
    public void handlePayOSWebhook(Object webhookBody) {
        WebhookData data;
        try {
            data = payOS.client().webhooks().verify(webhookBody);
        } catch (RuntimeException ex) {
            log.warn("Rejected PayOS webhook: {}", ex.getMessage());
            throw new BusinessException("Invalid PayOS webhook");
        }
        if (!"00".equals(data.getCode())) {
            return;
        }
        // PayOS sends a test webhook (orderCode 123) when the URL is registered: just accept it.
        paymentRepository.findByPayosOrderCode(data.getOrderCode()).ifPresent(p -> {
            // CANCELLED / FAILED here means the transfer arrived after the order was closed or paid another way.
            if (p.getStatus() != PaymentStatus.SUCCESS && p.getAmount().longValue() == data.getAmount()) {
                markPaid(p, data.getReference(), null);
                refundUnexpectedMoney(p.getOrder(), p.getAmount());
            }
        });
    }

    @Override
    public void cancelPayOSLink(Account customer, Integer orderId) {
        Order order = getOrderForPayment(customer, orderId);
        Payment payment = pendingPayment(order);
        if (payment == null || payment.getPayosOrderCode() == null) {
            return;
        }
        if (payOS.isConfigured()) {
            try {
                payOS.client().paymentRequests().cancel(payment.getPayosOrderCode(), "Customer left the checkout page");
            } catch (RuntimeException ex) {
                log.info("PayOS cancel ignored for order {}: {}", orderId, ex.getMessage());
            }
        }
        payment.clearLink();
        paymentRepository.save(payment);
    }

    // ------------------------------------------------------------------ staff side

    @Override
    public void confirmPayment(Account user, Integer paymentId) {
        Payment payment = getPayment(paymentId);
        checkBranchUser(user, payment.getOrder());
        if (payment.getStatus() != PaymentStatus.PENDING || payment.getPaymentType() == PaymentType.REFUND) {
            throw new BusinessException("Chỉ xác nhận được khoản thanh toán đang chờ.");
        }
        markPaid(payment, payment.getTransactionCode(), user);
        refundUnexpectedMoney(payment.getOrder(), payment.getAmount());
    }

    @Override
    public void rejectPayment(Account user, Integer paymentId, String reason) {
        Payment payment = getPayment(paymentId);
        checkBranchUser(user, payment.getOrder());
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("Chỉ từ chối được khoản thanh toán đang chờ.");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Vui lòng nhập lý do.");
        }
        payment.setStatus(PaymentStatus.FAILED);
        payment.setProcessedBy(user);
        payment.setNote(reason.trim());
        payment.clearLink();
        paymentRepository.save(payment);
        recalculate(payment.getOrder());
    }

    @Override
    public void recordCounterPayment(Account user, Integer orderId, PaymentMethod method, String transactionCode) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        checkBranchUser(user, order);
        if (!order.getStatus().isActive()) {
            throw new BusinessException("Đơn " + order.getCode() + " đang ở trạng thái \"" + order.getStatus().getLabel()
                    + "\" nên không thể thu tiền.");
        }
        BigDecimal owed = order.getRemainingAmount();
        if (owed.signum() <= 0) {
            throw new BusinessException("Đơn này đã được thanh toán đủ.");
        }
        if (method != PaymentMethod.CASH) {
            if (transactionCode == null || transactionCode.isBlank()) {
                throw new BusinessException("Vui lòng nhập mã giao dịch.");
            }
            if (paymentRepository.existsByTransactionCode(transactionCode.trim())) {
                throw new BusinessException("Mã giao dịch này đã được sử dụng.");
            }
        }
        cancelPending(order);
        Payment p = new Payment();
        p.setOrder(order);
        p.setPaymentType(order.getPaidAmount().signum() > 0 ? PaymentType.REMAINING : PaymentType.FULL);
        p.setPaymentMethod(method);
        p.setAmount(owed);
        p.setStatus(PaymentStatus.SUCCESS);
        p.setTransactionCode(transactionCode == null || transactionCode.isBlank() ? null : transactionCode.trim());
        p.setProcessedBy(user);
        p.setPaidAt(LocalDateTime.now());
        p.setNote("Thu tại quầy");
        financeService.assignReceivingAccount(p);
        order.getPayments().add(paymentRepository.save(p));
        recalculate(order);
    }

    @Override
    public void requestRefund(Order order, Account by, BigDecimal amount, String reason) {
        BigDecimal paid = order.getPaidAmount();
        if (amount == null || amount.signum() <= 0 || paid.signum() <= 0) {
            return;
        }
        Payment p = new Payment();
        p.setOrder(order);
        p.setPaymentType(PaymentType.REFUND);
        p.setPaymentMethod(order.getPaymentMethod());
        p.setAmount(amount.min(paid));
        p.setStatus(PaymentStatus.PENDING);
        p.setProcessedBy(by);
        p.setNote(reason);
        order.getPayments().add(paymentRepository.save(p));
        recalculate(order);
    }

    @Override
    public void completeRefund(Account user, Integer paymentId, String transactionCode) {
        Payment refund = getPayment(paymentId);
        checkBranchUser(user, refund.getOrder());
        if (refund.getPaymentType() != PaymentType.REFUND || refund.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("Khoản hoàn tiền này không ở trạng thái chờ trả.");
        }
        refund.setStatus(PaymentStatus.SUCCESS);
        refund.setTransactionCode(transactionCode == null || transactionCode.isBlank() ? null : transactionCode.trim());
        refund.setProcessedBy(user);
        refund.setPaidAt(LocalDateTime.now());
        financeService.assignReceivingAccount(refund);
        paymentRepository.save(refund);
        recalculate(refund.getOrder());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> findPendingRefunds(Branch branch) {
        return paymentRepository.findPendingRefunds(branch);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> findAllPendingRefunds() {
        return paymentRepository.findAllPendingRefunds();
    }

    @Override
    public void cancelPending(Order order) {
        for (Payment p : paymentRepository.findPendingIncoming(order)) {
            if (p.getPayosOrderCode() != null && p.hasActiveLink() && payOS.isConfigured()) {
                try {
                    payOS.client().paymentRequests().cancel(p.getPayosOrderCode(), "Order closed");
                } catch (RuntimeException ex) {
                    log.info("PayOS cancel ignored for payment {}: {}", p.getPaymentId(), ex.getMessage());
                }
            }
            p.setStatus(PaymentStatus.CANCELLED);
            p.clearLink();
            paymentRepository.save(p);
        }
    }

    /** BR24: UNPAID / DEPOSIT_PAID / PAID from money in, REFUND_PENDING / REFUNDED from refunds. */
    @Override
    public void recalculate(Order order) {
        BigDecimal in = BigDecimal.ZERO;
        BigDecimal out = BigDecimal.ZERO;
        boolean refundPending = false;
        for (Payment p : paymentRepository.findByOrderOrderByCreatedAtAsc(order)) {
            if (p.getPaymentType() == PaymentType.REFUND) {
                if (p.getStatus() == PaymentStatus.SUCCESS) {
                    out = out.add(p.getAmount());
                } else if (p.getStatus() == PaymentStatus.PENDING) {
                    refundPending = true;
                }
            } else if (p.getStatus() == PaymentStatus.SUCCESS) {
                in = in.add(p.getAmount());
            }
        }
        BigDecimal net = in.subtract(out);
        OrderPaymentStatus status;
        if (refundPending) {
            status = OrderPaymentStatus.REFUND_PENDING;
        } else if (out.signum() > 0 && net.signum() <= 0) {
            status = OrderPaymentStatus.REFUNDED;
        } else if (net.compareTo(order.getTotalAmount()) >= 0 && net.signum() > 0) {
            status = OrderPaymentStatus.PAID;
        } else if (order.getDepositRequired().signum() > 0 && net.compareTo(order.getDepositRequired()) >= 0) {
            status = OrderPaymentStatus.DEPOSIT_PAID;
        } else if (out.signum() > 0) {
            status = OrderPaymentStatus.REFUNDED; // partly refunded, the rest kept (e.g. the delivery fee of a failed delivery)
        } else {
            status = OrderPaymentStatus.UNPAID;
        }
        order.setPaymentStatus(status);
        if (status == OrderPaymentStatus.PAID || status == OrderPaymentStatus.DEPOSIT_PAID) {
            order.setPaymentDeadline(null); // S4: a paid order no longer expires
        }
        orderRepository.save(order);
    }

    // ------------------------------------------------------------------ helpers

    private void markPaid(Payment payment, String transactionCode, Account by) {
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());
        if (transactionCode != null && !transactionCode.isBlank() && !paymentRepository.existsByTransactionCode(transactionCode)) {
            payment.setTransactionCode(transactionCode.length() > 50 ? transactionCode.substring(0, 50) : transactionCode);
        }
        if (by != null) {
            payment.setProcessedBy(by);
        }
        payment.clearLink();
        financeService.assignReceivingAccount(payment);
        paymentRepository.save(payment);
        recalculate(payment.getOrder());
    }

    /**
     * Money that reached the bank but is not owed: the whole payment when the order is already closed,
     * or the part above the total when the order was also paid another way. It is recorded, then refunded.
     */
    private void refundUnexpectedMoney(Order order, BigDecimal received) {
        BigDecimal excess = order.getPaidAmount().subtract(order.getTotalAmount()).max(BigDecimal.ZERO);
        boolean closed = !order.getStatus().isActive() && !OrderStatus.FINISHED.contains(order.getStatus());
        BigDecimal back = closed ? received : excess.min(received);
        if (back.signum() > 0) {
            requestRefund(order, null, back, closed
                    ? "Tiền chuyển đến sau khi đơn đã đóng"
                    : "Đơn bị thanh toán hai lần");
        }
    }

    private Payment getPayment(Integer paymentId) {
        return paymentRepository.findById(paymentId).orElseThrow(() -> new NotFoundException("Không tìm thấy khoản thanh toán"));
    }

    /** Staff / Manager may only handle payments of their own branch; Admin may handle all. */
    private void checkBranchUser(Account user, Order order) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        boolean sameBranch = (user.getRole() == Role.STAFF || user.getRole() == Role.MANAGER)
                && user.getBranch() != null && order.getBranch() != null
                && user.getBranch().getBranchId().equals(order.getBranch().getBranchId());
        if (!sameBranch) {
            throw new BusinessException("Bạn chỉ được xử lý thanh toán của chi nhánh mình.");
        }
    }

    /** PayOS orderCode must be unique per link: payment id + time, kept below 2^53. */
    private long newOrderCode(Payment payment) {
        long seconds = System.currentTimeMillis() / 1000 % 1_000_000_000L;
        return payment.getPaymentId() * 1_000_000_000L + seconds;
    }

    /** PayOS description: max 25 characters, shown in the customer's bank app. */
    private String description(Order order, Payment payment) {
        String text = "ML" + String.format("%04d", order.getOrderId()) + " " + payment.getPaymentType().name();
        return text.length() > 25 ? text.substring(0, 25) : text;
    }

    @Override
    public void assignReceivingAccount(Payment payment) {
        financeService.assignReceivingAccount(payment);
    }
}
