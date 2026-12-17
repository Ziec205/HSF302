package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.order.OrderType;
import java.time.LocalDate;
import java.util.List;

public interface CartService {

    
    void add(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity);

    
    void switchBranch(Cart cart, Integer branchId);

    /** Sets the exact quantity of one item; 0 removes it. */
    void setQuantity(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity);

    /** Names of the items in the cart that the branch does not sell. */
    List<String> findNotSoldAt(Cart cart, Integer branchId);

    /** Moves the cart to another branch: items sold there are kept, the others are removed. Returns the removed names. */
    List<String> moveToBranch(Cart cart, Integer branchId);

    CartView price(Cart cart, LocalDate day);

    
    OrderType classify(CartView view);
}
