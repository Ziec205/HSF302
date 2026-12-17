package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.RecurringOrderDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import java.time.LocalDate;
import java.util.List;

public interface RecurringOrderService {

    List<RecurringOrder> findByCustomer(Account customer);

    RecurringOrder getForCustomer(Account customer, Integer id);

    
    RecurringOrder create(Account customer, Cart cart, RecurringOrderDTO dto);

    void pause(Account customer, Integer id);

    void resume(Account customer, Integer id);

    void cancel(Account customer, Integer id);

    
    int generateOrdersFor(LocalDate day);
}
