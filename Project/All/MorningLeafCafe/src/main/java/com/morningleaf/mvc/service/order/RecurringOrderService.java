package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.RecurringOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import java.time.LocalDate;
import java.util.List;

/** Weekly recurring orders (BR32). */
public interface RecurringOrderService {

    List<RecurringOrder> findByCustomer(Account customer);

    RecurringOrder getForCustomer(Account customer, Integer id);

    /** Saves the plan from the current cart lines (single branch). */
    RecurringOrder create(Account customer, Cart cart, RecurringOrderDTO dto);

    void pause(Account customer, Integer id);

    void resume(Account customer, Integer id);

    void cancel(Account customer, Integer id);

    /**
     * Scheduled daily: creates the orders of the given day for every active plan.
     * A plan is skipped (not failed) when the branch is closed, the slot is full or a dish is sold out;
     * the customer sees the skip reason. Returns the number of orders created.
     */
    int generateOrdersFor(LocalDate day);
}
