package com.morningleaf.mvc.controller.staff.packing;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.PackingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.time.LocalDate;

/** Packing page: one card per order being prepared, sorted by pickup slot. Staff bags each order, then marks it ready. */
@Controller
@RequestMapping("/staff/packing")
public class StaffPackingController {

    private final AccountService accountService;
    private final PackingService packingService;

    public StaffPackingController(AccountService accountService, PackingService packingService) {
        this.accountService = accountService;
        this.packingService = packingService;
    }

    @GetMapping
    public String page(Principal principal, Model model) {
        Branch branch = currentAccount(principal).getBranch();
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "staff/packing";
        }
        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("slots", packingService.findSlots(branch));
        return "staff/packing";
    }

    private Account currentAccount(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
