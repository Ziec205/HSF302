package com.morningleaf.mvc.config;

import com.morningleaf.mvc.dto.order.Cart;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AccountService;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** V1: values every page layout needs (signed-in user for header / sidebar, cart badge). */
@ControllerAdvice
public class GlobalModelAttributes {

    private final AccountService accountService;

    public GlobalModelAttributes(AccountService accountService) {
        this.accountService = accountService;
    }

    /** Null for guests. */
    @ModelAttribute("currentUser")
    public Account currentUser(Principal principal) {
        if (principal == null) {
            return null;
        }
        return accountService.getByUsername(principal.getName());
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        Object cart = session.getAttribute(Cart.SESSION_KEY);
        return cart instanceof Cart c ? c.getTotalQuantity() : 0;
    }
}
