package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.time.LocalDate;

/** Prices the session cart from the database (BR13). */
public interface CartService {

    void add(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity);

    CartView price(Cart cart, LocalDate day);

    /** NORMAL or BULK depending on the size (Business Plan 9.2). */
    OrderType classify(CartView view);
}
