package com.morningleaf.mvc.controller.staff.kitchen;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.KitchenService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Map;

/** Kitchen board: what to cook on a day, per pickup slot. No order codes or customer names. */
@Controller
@RequestMapping("/staff/kitchen")
public class StaffKitchenController {
    private final AccountService accountService;
    private final KitchenService kitchenService;

    public StaffKitchenController(AccountService accountService, KitchenService kitchenService) {
        this.accountService = accountService;
        this.kitchenService = kitchenService;
    }

    @GetMapping
    public String board(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                        Principal principal, Model model) {
        Branch branch = currentAccount(principal).getBranch();
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "staff/kitchen";
        }

        model.addAttribute("branchName", branch.getBranchName());
        LocalDate today = LocalDate.now();
        Map<LocalDate, Long> days = kitchenService.findWorkDays(branch);
        LocalDate selected = day == null || day.isBefore(today) ? firstDayToCook(days) : day;
        days.putIfAbsent(selected, 0L); // the last order of the chosen day was just finished
        model.addAttribute("today", today);
        model.addAttribute("day", selected);
        model.addAttribute("days", days);
        model.addAttribute("slots", kitchenService.findBoard(branch, selected));
        model.addAttribute("ingredients", kitchenService.findIngredientNeeds(branch, selected));
        return "staff/kitchen";
    }

    @PostMapping("/done")
    public String done(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       @RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.markDone(currentAccount(principal), day == null ? LocalDate.now() : day, slotId, dishId);
        redirect.addFlashAttribute("success", "Đã đánh dấu làm xong.");
        redirect.addAttribute("day", day == null ? null : day.toString()); // ISO text, not the Vietnamese date format
        return "redirect:/staff/kitchen";
    }

    @PostMapping("/undo")
    public String undo(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       @RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.undoDone(currentAccount(principal), day == null ? LocalDate.now() : day, slotId, dishId);
        redirect.addFlashAttribute("success", "Đã hoàn tác.");
        redirect.addAttribute("day", day == null ? null : day.toString()); // ISO text, not the Vietnamese date format
        return "redirect:/staff/kitchen";
    }

    /** Today while it has orders to cook, otherwise the next day that has some (staff may start those early). */
    private static LocalDate firstDayToCook(Map<LocalDate, Long> days) {
        for (Map.Entry<LocalDate, Long> entry : days.entrySet()) {
            if (entry.getValue() > 0) {
                return entry.getKey();
            }
        }
        return days.keySet().iterator().next();
    }

    private Account currentAccount(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
