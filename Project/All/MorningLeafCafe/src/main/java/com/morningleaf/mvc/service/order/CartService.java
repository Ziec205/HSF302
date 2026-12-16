package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.order.OrderType;
import java.time.LocalDate;

/** Prices the session cart from the database (BR13). */
public interface CartService {

    /**
     * BR28: a cart holds dishes of one branch only. Adding from another branch throws
     * BusinessException; the page then offers "checkout current cart" or "clear and switch branch".
     */
    void add(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity);

    /** Empties the cart and binds it to a new branch. */
    void switchBranch(Cart cart, Integer branchId);

    CartView price(Cart cart, LocalDate day);

    /** NORMAL or BULK depending on the size (Business Plan 9.2). */
    OrderType classify(CartView view);
}
