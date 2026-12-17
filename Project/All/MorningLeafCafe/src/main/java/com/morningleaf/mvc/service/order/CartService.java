package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.order.OrderType;
import java.time.LocalDate;

public interface CartService {

    
    void add(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity);

    
    void switchBranch(Cart cart, Integer branchId);

    CartView price(Cart cart, LocalDate day);

    
    OrderType classify(CartView view);
}
