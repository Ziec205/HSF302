package com.morningleaf.mvc.controller.customer.cart;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.order.CartService;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {
    private final CartService cartService;
    private final BranchService branchService;
    private final AppSettings appSettings;

    public CartController(CartService cartService, BranchService branchService, AppSettings appSettings) {
        this.cartService = cartService;
        this.branchService = branchService;
        this.appSettings = appSettings;
    }

    @GetMapping
    public String view(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       HttpSession session, Model model) {
        List<LocalDate> days = bookableDays();
        LocalDate selectedDay = day;
        if (selectedDay == null) {
            selectedDay = days.get(0);
        }
        if (!days.contains(selectedDay)) {
            model.addAttribute("error", "Bạn chỉ có thể đặt từ hôm nay đến tối đa "
                    + appSettings.getMaxDaysAhead() + " ngày tới. Đang hiển thị hôm nay.");
            selectedDay = days.get(0);
        }

        CartView cart = cartService.price(getCart(session), selectedDay);
        model.addAttribute("cart", cart);
        model.addAttribute("days", days);
        model.addAttribute("day", selectedDay);
        model.addAttribute("today", days.get(0));
        if (!cart.isEmpty()) {
            model.addAttribute("bulk", cartService.classify(cart) == OrderType.BULK);
            model.addAttribute("normalMaxItems", appSettings.getNormalMaxItems());
            model.addAttribute("normalMaxPerItem", appSettings.getNormalMaxPerItem());
            model.addAttribute("bulkDepositPercent", appSettings.getBulkDepositPercent());
        }
        return "customer/cart/cart";
    }

    @PostMapping ("/add")
    public String add(@RequestParam Integer branchId,
                      @RequestParam CartLine.Type type,
                      @RequestParam Integer refId,
                      @RequestParam(defaultValue = "1") int quantity,
                      @RequestParam(required = false) String tab,
                      @RequestParam(required = false) String day,
                      HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);

        boolean cartHasItems = !cart.isEmpty();
        boolean otherBranch = false;
        if (cart.getBranchId() != null) {
            otherBranch = !cart.getBranchId().equals(branchId);
        }
        if (cartHasItems && otherBranch) {
            Branch target = branchService.getById(branchId);
            redirect.addFlashAttribute("switchBranchId", branchId);
            redirect.addFlashAttribute("switchBranchName", target.getBranchName());
            redirect.addFlashAttribute("pendingType", type);
            redirect.addFlashAttribute("pendingRefId", refId);
            redirect.addFlashAttribute("pendingQuantity", quantity);
            return "redirect:/cart";
        }

        cartService.add(cart, branchId, type, refId, quantity);
        redirect.addFlashAttribute("success", "Đã thêm vào giỏ hàng.");
        redirect.addAttribute("branchId", branchId);
        redirect.addAttribute("tab", tab);
        redirect.addAttribute("day", day);
        return "redirect:/menu";
    }

    /** Same as {@link #add} for js/cart.js: answers with JSON, so the menu page stays where it is. */
    @PostMapping(value = "/add", headers = "X-Requested-With=fetch")
    @ResponseBody
    public Map<String, Object> addWithoutReload(@RequestParam Integer branchId,
                                                @RequestParam CartLine.Type type,
                                                @RequestParam Integer refId,
                                                @RequestParam(defaultValue = "1") int quantity,
                                                HttpSession session) {
        Cart cart = getCart(session);
        if (!cart.isEmpty() && cart.getBranchId() != null && !cart.getBranchId().equals(branchId)) {
            return Map.of("ok", false, "needsConfirm", true);
        }
        try {
            cartService.add(cart, branchId, type, refId, quantity);
        } catch (BusinessException | NotFoundException ex) {
            return Map.of("ok", false, "message", ex.getMessage());
        }
        return Map.of("ok", true, "message", "Đã thêm vào giỏ hàng.", "count", cart.getTotalQuantity());
    }

    @PostMapping("/remove")
    public String remove(@RequestParam CartLine.Type type,
                         @RequestParam Integer refId,
                         @RequestParam(required = false) String day,
                         HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        cart.remove(type, refId);
        clearIfEmpty(cart);
        redirect.addAttribute("day", day);
        return "redirect:/cart";
    }

    @PostMapping("/update")
    public String update(@RequestParam CartLine.Type type,
                         @RequestParam Integer refId,
                         @RequestParam int quantity,
                         @RequestParam(required = false) String day,
                         HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        CartLine line = cart.find(type, refId);
        if (line != null) {
            int difference = quantity - line.getQuantity();
            if (difference > 0) {
                cartService.add(cart, cart.getBranchId(), type, refId, difference);
            } else {
                cart.update(type, refId, quantity);
                clearIfEmpty(cart);
            }
        }
        redirect.addAttribute("day", day);
        return  "redirect:/cart";
    }

    private void clearIfEmpty(Cart cart) {
        if (cart.isEmpty()) {
            cart.clear();
        }
    }

    @PostMapping("/clear")
    public String clear(HttpSession session, RedirectAttributes redirect) {
        getCart(session).clear();
        redirect.addFlashAttribute("success", "Giỏ hàng đã được làm trống.");
        return "redirect:/cart";
    }

    @PostMapping("/switch-branch")
    public String switchBranch(@RequestParam Integer branchId,
                                @RequestParam(required = false) CartLine.Type type,
                                @RequestParam(required = false) Integer refId,
                                @RequestParam(defaultValue = "1") int quantity,
                                HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        cartService.switchBranch(cart, branchId);
        if (type != null && refId != null) {
            cartService.add(cart, branchId, type, refId, quantity);
        }
        redirect.addFlashAttribute("success", "Giỏ hàng đã chuyển sang chi nhánh mới.");
        return "redirect:/cart";
    }

    private Cart getCart(HttpSession session) {
        Object saved = session.getAttribute(Cart.SESSION_KEY);
        if (saved instanceof Cart) {
            return (Cart) saved;
        }
        Cart cart = new Cart();
        session.setAttribute(Cart.SESSION_KEY, cart);
        return cart;
    }

    private List<LocalDate> bookableDays() {
        List<LocalDate> days = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= appSettings.getMaxDaysAhead(); i++) {
            days.add(today.plusDays(i));
        }
        return days;
    }
}
