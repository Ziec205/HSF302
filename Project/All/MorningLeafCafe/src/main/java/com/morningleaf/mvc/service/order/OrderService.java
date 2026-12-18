package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CheckoutDTO;
import com.morningleaf.mvc.dto.order.request.StaffCreateOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.DeliveryFailReason;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.RejectReason;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface OrderService {

    
    Order checkout(Account customer, Cart cart, CheckoutDTO dto);

    
    Order createByStaff(Account staff, StaffCreateOrderDTO dto);

    Order getById(Integer id);

    
    Order getForCustomer(Account customer, Integer orderId);

    
    Order getForBranchUser(Account user, Integer orderId);

    List<Order> findByCustomer(Account customer);

    List<Order> findQueue(Branch branch, LocalDate day);

    List<Order> findPendingBulk(Branch branch);

    List<Order> findByBranch(Branch branch);

    List<Order> findAll();

    
    BigDecimal refundIfCancelledNow(Order order);

    
    void cancelByCustomer(Account customer, Integer orderId);

    
    void cancelByStore(Account user, Integer orderId, String reason);

    void cancelForBranchClose(Account admin, Integer orderId, String reason);

    
    void changeStatus(Account user, Integer orderId, OrderStatus target, String reason);

    
    void failDelivery(Account user, Integer orderId, DeliveryFailReason reason, String detail);

    
    void approveBulk(Account manager, Integer orderId);

    /**
     * Rejects a bulk order with one of the standard reasons (note required for OTHER): the deposit is refunded,
     * and the customer gets a compensation voucher unless the reason is SUSPECTED_FAKE. Returns true when a voucher was issued.
     */
    boolean rejectBulk(Account manager, Integer orderId, RejectReason reasonCode, String note);

    
    int expireUnpaidOrders();

    boolean isLate(Order order);

    
    int compensateLateOrders();
}
