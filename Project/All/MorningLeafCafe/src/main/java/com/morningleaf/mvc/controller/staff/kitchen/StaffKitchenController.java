package com.morningleaf.mvc.controller.staff.kitchen;

import com.morningleaf.mvc.dto.order.response.KitchenSlotDTO;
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
import java.util.List;
import java.util.Map;

/** Kitchen board: what to cook, per pickup day and slot. An order shows up as soon as staff presses "Start preparing". No order codes or customer names. */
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
        Map<LocalDate, List<KitchenSlotDTO>> boards = kitchenService.findBoards(branch);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("boards", boards);
        model.addAttribute("ingredients", kitchenService.findIngredientNeeds(branch));
        return "staff/kitchen";
    }

    @PostMapping("/done")
    public String done(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       @RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.markDone(currentAccount(principal), day == null ? LocalDate.now() : day, slotId, dishId);
        redirect.addFlashAttribute("success", "Đã đánh dấu làm xong.");
        return "redirect:/staff/kitchen";
    }

    @PostMapping("/undo")
    public String undo(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       @RequestParam Integer slotId, @RequestParam Integer dishId,
                       Principal principal, RedirectAttributes redirect) {
        kitchenService.undoDone(currentAccount(principal), day == null ? LocalDate.now() : day, slotId, dishId);
        redirect.addFlashAttribute("success", "Đã hoàn tác.");
        return "redirect:/staff/kitchen";
    }

    private Account currentAccount(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
