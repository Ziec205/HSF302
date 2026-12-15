package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.Cart;
import com.morningleaf.mvc.dto.order.CheckoutDTO;
import com.morningleaf.mvc.dto.order.StaffCreateOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.DeliveryFailReason;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Order placement and the status workflow (BR10-BR18, BR28-BR31). */
public interface OrderService {

    /** One order = one branch (BR28). Applies pre-order discount and voucher. */
    Order checkout(Account customer, Cart cart, CheckoutDTO dto);

    /** Staff/Manager creates an order at the counter for a registered or walk-in customer. */
    Order createByStaff(Account staff, StaffCreateOrderDTO dto);

    Order getById(Integer id);

    /** Customer may only read own orders. */
    Order getForCustomer(Account customer, Integer orderId);

    /** Staff / manager may only read orders of their branch. */
    Order getForBranchUser(Account user, Integer orderId);

    List<Order> findByCustomer(Account customer);

    List<Order> findQueue(Branch branch, LocalDate day);

    List<Order> findPendingBulk(Branch branch);

    List<Order> findByBranch(Branch branch);

    List<Order> findAll();

    /** Amount the customer would get back if the order were cancelled now (shown before cancelling, BR31). */
    BigDecimal refundIfCancelledNow(Order order);

    /** Customer cancels; refund rule depends on how close to pickup time (BR31). */
    void cancelByCustomer(Account customer, Integer orderId);

    /** Store cancels (out of stock, branch closed): full refund + compensation voucher (BR31). */
    void cancelByStore(Account user, Integer orderId, String reason);

    /**
     * Admin cancels an in-store open order (including READY) while preparing a paused branch
     * for permanent closure: full refund + compensation voucher.
     */
    void cancelForBranchClose(Account admin, Integer orderId, String reason);

    /** Staff moves an order forward (Confirmed -> Preparing -> Ready -> Completed / No-show, or Ready -> Out for delivery -> Delivered); sets readyAt / completedAt. */
    void changeStatus(Account user, Integer orderId, OrderStatus target, String reason);

    /** Delivery could not be handed over: refund depends on whose fault it is; a reason is required. */
    void failDelivery(Account user, Integer orderId, DeliveryFailReason reason, String detail);

    /** Manager approves a bulk order once the deposit is paid (F-BM04). */
    void approveBulk(Account manager, Integer orderId);

    void rejectBulk(Account manager, Integer orderId, String reason);

    /** S4: cancels orders whose payment was not made in time. */
    int expireUnpaidOrders();

    boolean isLate(Order order);

    /** BR30 (scheduled): issues one late-compensation voucher per late order. */
    int compensateLateOrders();
}
