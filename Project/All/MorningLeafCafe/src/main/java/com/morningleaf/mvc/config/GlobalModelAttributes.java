package com.morningleaf.mvc.config;

import com.morningleaf.mvc.dto.order.request.Cart;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** V1: values the master page needs (cart badge, current path for the active menu).
 *  currentUser is provided by AuthController (works for form login and Google OAuth2). */
@ControllerAdvice
public class GlobalModelAttributes {


    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        Object cart = session.getAttribute(Cart.SESSION_KEY);
        return cart instanceof Cart c ? c.getTotalQuantity() : 0;
    }

    /** Path without context path, e.g. "/admin/accounts" - used to highlight the active menu item. */
    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
