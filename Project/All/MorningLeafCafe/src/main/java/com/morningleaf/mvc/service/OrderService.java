package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.time.LocalDate;
import java.util.List;

/** Order placement and the status workflow (BR10-BR18, Business Plan 9). */
public interface OrderService {

    Order checkout(Account customer, Cart cart, CheckoutDTO dto);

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

    void cancelByCustomer(Account customer, Integer orderId);

    /** Staff moves an order forward (Confirmed -> Preparing -> Ready -> Completed / No-show). */
    void changeStatus(Account user, Integer orderId, OrderStatus target, String reason);

    /** Manager approves a bulk order once the deposit is paid (F-BM04). */
    void approveBulk(Account manager, Integer orderId);

    void rejectBulk(Account manager, Integer orderId, String reason);

    /** S4: cancels orders whose payment was not made in time. */
    int expireUnpaidOrders();

    boolean isLate(Order order);

    void addHistory(Order order, String status, Account by, String note);
}
