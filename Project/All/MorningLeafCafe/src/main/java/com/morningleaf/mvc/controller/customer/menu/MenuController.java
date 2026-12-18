package com.morningleaf.mvc.controller.customer.menu;

import java.util.Map;
import java.util.HashMap;
import java.math.BigDecimal;
import jakarta.servlet.http.HttpSession;
import com.morningleaf.mvc.service.order.CartService;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.request.BranchDTO;
import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.menu.MediaType;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import com.morningleaf.mvc.service.menu.DishMediaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
public class MenuController {
    private static final String TAB_ALL = "ALL";
    private static final List<String> TABS = List.of("ALL", "FOOD", "DRINK", "COMBO");

    private final BranchService branchService;
    private final BranchMenuService branchMenuService;
    private final DishMediaService dishMediaService;
    private final AppSettings appSettings;
    private final CartService cartService;

    public MenuController(BranchService branchService, BranchMenuService branchMenuService, DishMediaService dishMediaService, AppSettings appSettings,
                          CartService cartService) {
        this.branchService = branchService;
        this.branchMenuService = branchMenuService;
        this.dishMediaService = dishMediaService;
        this.appSettings = appSettings;
        this.cartService = cartService;
    }

    @GetMapping("/menu")
    public String menu(@RequestParam(required = false) Integer branchId,
                       @RequestParam(required = false) String tab,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       HttpSession session, Model model) {
        Cart cart = session.getAttribute(Cart.SESSION_KEY) instanceof Cart saved ? saved : new Cart();

        List<BranchDTO> openBranches = new ArrayList<>();
        for (Branch branch : branchService.findOpen()) {
            openBranches.add(branchService.toDto(branch));
        }
        model.addAttribute("branches", openBranches);

        if (branchId == null) {
            if (openBranches.isEmpty()) {
                model.addAttribute("noBranch", true);
                return "customer/menu/list";
            }
            // Come back to the branch the customer is already ordering from.
            branchId = cart.isEmpty() || cart.getBranchId() == null ? openBranches.get(0).getBranchId() : cart.getBranchId();
        }
        Branch branch = branchService.getById(branchId);

        String selectedTab = normalizeTab(tab);
        List<LocalDate> days = bookableDays();
        LocalDate selectedDay = day;
        if (selectedDay == null) {
            selectedDay = days.get(0);
        }
        if (!days.contains(selectedDay)) {
            model.addAttribute("error", "Bạn chỉ có thể đặt từ hôm nay đến tối đa "
                    + appSettings.getMaxDaysAhead() + " ngày tới. Đang hiển thị thực đơn hôm nay.");
            selectedDay = days.get(0);
        }

        // Every item is sent; the tabs only show or hide them in the page, so changing tab is instant.
        List<MenuEntryView> entries = branchMenuService.buildMenu(branch, selectedDay);

        Map<String, Integer> cartQuantities = new HashMap<>();
        if (branch.getBranchId().equals(cart.getBranchId())) {
            for (CartLine line : cart.getLines()) {
                cartQuantities.put(line.getType() + "-" + line.getRefId(), line.getQuantity());
            }
        }
        model.addAttribute("cartQuantities", cartQuantities);
        model.addAttribute("cartTotal", cart.isEmpty() ? BigDecimal.ZERO : cartService.price(cart, LocalDate.now()).getTotal());

        model.addAttribute("branch", branchService.toDto(branch));
        model.addAttribute("branchHours", branch.getHoursLabel());
        model.addAttribute("branchOpen", branch.isOpen());
        model.addAttribute("branchClosedForGood", branch.getStatus() == BranchStatus.CLOSED);
        model.addAttribute("entries", entries);
        model.addAttribute("tabs", TABS);
        model.addAttribute("tab", selectedTab);
        model.addAttribute("days", days);
        model.addAttribute("day", selectedDay);
        model.addAttribute("today", days.get(0));

        return "customer/menu/list";
    }

    @GetMapping("/items/{id}")
    public String dishDetail(@PathVariable Integer id, @RequestParam(required = false) Integer branchId, Model model) {
        Dish dish = branchMenuService.getCatalogueDish(id);
        Branch branch = pickBranch(branchId);
        if (branch == null) {
            return "redirect:/menu";
        }

        List<DishMediaDTO> photos = new ArrayList<>();
        List<DishMediaDTO> videos = new ArrayList<>();
        for (DishMediaDTO media : dishMediaService.findByDish(dish.getDishId())) {
            if (media.getMediaType() == MediaType.VIDEO) {
                videos.add(media);
            } else {
                photos.add(media);
            }
        }

        model.addAttribute("entry", branchMenuService.buildDishEntry(branch, dish, LocalDate.now()));
        model.addAttribute("photos", photos);
        model.addAttribute("videos", videos);
        model.addAttribute("branch", branchService.toDto(branch));
        return "customer/detail";
    }

    @GetMapping("/combos/{id}")
    public String comboDetail(@PathVariable Integer id, @RequestParam(required = false) Integer branchId, Model model) {
        Combo combo = branchMenuService.getActiveCombo(id);
        Branch comboBranch = combo.getBranch();
        Branch branch = comboBranch;
        if (branchId != null) {
            branch = branchService.getById(branchId);
        }
        boolean otherBranch = !comboBranch.getBranchId().equals(branch.getBranchId());

        model.addAttribute("entry", branchMenuService.buildComboEntry(branch, combo, LocalDate.now()));
        model.addAttribute("photos", new ArrayList<DishMediaDTO>());
        model.addAttribute("videos", new ArrayList<DishMediaDTO>());
        model.addAttribute("branch", branchService.toDto(branch));
        model.addAttribute("otherBranch", otherBranch);
        model.addAttribute("comboBranch", branchService.toDto(comboBranch));
        return "customer/detail";
    }

    private Branch pickBranch(Integer branchId) {
        if (branchId != null) {
            return branchService.getById(branchId);
        }
        List<Branch> open = branchService.findOpen();
        if (open.isEmpty()) {
            return null;
        }
        return open.get(0);
    }

    private String normalizeTab(String tab) {
        if (tab == null) {
            return TAB_ALL;
        }
        String upper = tab.trim().toUpperCase();
        if (TABS.contains(upper)) {
            return upper;
        }
        return TAB_ALL;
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
