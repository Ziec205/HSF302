package com.morningleaf.mvc.controller.customer.cart;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.config.ViewFormat;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.order.CartService;
import jakarta.servlet.http.HttpServletRequest;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {
    private final CartService cartService;
    private final BranchService branchService;
    private final AppSettings appSettings;
    private final ViewFormat viewFormat;

    public CartController(CartService cartService, BranchService branchService, AppSettings appSettings,
                          ViewFormat viewFormat) {
        this.cartService = cartService;
        this.branchService = branchService;
        this.appSettings = appSettings;
        this.viewFormat = viewFormat;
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
            boolean bulk = cartService.classify(cart) == OrderType.BULK;
            model.addAttribute("bulk", bulk);
            // The bill shows the deposit already here, like on the checkout page
            model.addAttribute("depositOrder", bulk || appSettings.needsDeposit(cart.getTotalQuantity()));
            model.addAttribute("depositAmount", cart.getTotal()
                    .multiply(BigDecimal.valueOf(appSettings.getBulkDepositPercent()))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP));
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

    /**
     * Sets the quantity of one item (the - / + buttons). js/cart.js gets JSON, so the page stays where it is.
     * needsConfirm: the cart belongs to another branch, the page asks before moving it.
     */
    @PostMapping(value = {"/quantity", "/add"}, headers = "X-Requested-With=fetch")
    @ResponseBody
    public Map<String, Object> quantityWithoutReload(@RequestParam Integer branchId,
                                                     @RequestParam CartLine.Type type,
                                                     @RequestParam Integer refId,
                                                     @RequestParam int quantity,
                                                     @RequestParam(defaultValue = "false") boolean move,
                                                     HttpServletRequest request, HttpSession session) {
        Cart cart = getCart(session);
        Map<String, Object> result = new LinkedHashMap<>();
        String message = "Đã thêm vào giỏ hàng.";
        try {
            if (!cart.isEmpty() && cart.getBranchId() != null && !cart.getBranchId().equals(branchId)) {
                if (!move) {
                    result.put("needsConfirm", true);
                    result.put("fromBranch", branchService.getById(cart.getBranchId()).getBranchName());
                    result.put("toBranch", branchService.getById(branchId).getBranchName());
                    result.put("itemCount", cart.getTotalQuantity());
                    result.put("notSold", cartService.findNotSoldAt(cart, branchId));
                    return result;
                }
                cartService.moveToBranch(cart, branchId);
                message = "Đã chuyển giỏ hàng sang " + branchService.getById(branchId).getBranchName() + ".";
                result.put("moved", true);
            }
            if (request.getRequestURI().endsWith("/add")) {
                cartService.add(cart, branchId, type, refId, quantity);
            } else {
                cartService.setQuantity(cart, branchId, type, refId, quantity);
            }
            result.put("ok", true);
        } catch (BusinessException | NotFoundException ex) {
            message = ex.getMessage();
            result.put("ok", false);
        }
        CartLine line = cart.find(type, refId);
        result.put("message", message);
        result.put("quantity", line == null ? 0 : line.getQuantity());
        result.put("count", cart.getTotalQuantity());
        result.put("total", viewFormat.vnd(cart.isEmpty() ? BigDecimal.ZERO : cartService.price(cart, LocalDate.now()).getTotal()));
        return result;
    }

    /** The - / + buttons without JavaScript. */
    @PostMapping("/quantity")
    public String quantity(@RequestParam Integer branchId, @RequestParam CartLine.Type type, @RequestParam Integer refId,
                           @RequestParam int quantity, HttpSession session, RedirectAttributes redirect) {
        Cart cart = getCart(session);
        if (!cart.isEmpty() && cart.getBranchId() != null && !cart.getBranchId().equals(branchId)) {
            return add(branchId, type, refId, quantity, null, null, session, redirect);
        }
        cartService.setQuantity(cart, branchId, type, refId, quantity);
        redirect.addAttribute("branchId", branchId);
        return "redirect:/menu";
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
        List<String> removed = cartService.moveToBranch(cart, branchId);
        if (type != null && refId != null) {
            cartService.add(cart, branchId, type, refId, quantity);
        }
        redirect.addFlashAttribute("success", "Giỏ hàng đã chuyển sang chi nhánh mới."
                + (removed.isEmpty() ? "" : " Đã bỏ món chi nhánh này không bán: " + String.join(", ", removed) + "."));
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
