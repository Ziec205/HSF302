package com.morningleaf.mvc.controller.staff.kitchen;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.KitchenService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

/** Kitchen board: what to cook today, per pickup slot. No order codes or customer names. */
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
    public String board(Principal principal, Model model) {
        Branch branch = currentAccount(principal).getBranch();
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "staff/kitchen";
        }

        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("slots", kitchenService.findBoard(branch));
        model.addAttribute("ingredients", kitchenService.findIngredientNeeds(branch));
        return "staff/kitchen";
    }

    @PostMapping("/done")
    public String done(@RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.markDone(currentAccount(principal), slotId, dishId);
        redirect.addFlashAttribute("success", "Đã đánh dấu làm xong.");
        return "redirect:/staff/kitchen";
    }

    @PostMapping("/undo")
    public String undo(@RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.undoDone(currentAccount(principal), slotId, dishId);
        redirect.addFlashAttribute("success", "Đã hoàn tác.");
        return "redirect:/staff/kitchen";
    }

    private Account currentAccount(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
