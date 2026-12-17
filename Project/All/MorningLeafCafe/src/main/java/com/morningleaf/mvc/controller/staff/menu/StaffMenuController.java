package com.morningleaf.mvc.controller.staff.menu;

import com.morningleaf.mvc.dto.menu.response.BranchDishViewDTO;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/staff/menu")
public class StaffMenuController {
    private final AccountService accountService;
    private final BranchMenuService branchMenuService;

    public StaffMenuController(AccountService accountService, BranchMenuService branchMenuService) {
        this.accountService = accountService;
        this.branchMenuService = branchMenuService;
    }

    @GetMapping
    public String list(Principal principal, Model model) {
        Branch branch = currentBranch(principal);
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "staff/menu";
        }

        LocalDate today = LocalDate.now();
        List<BranchDishViewDTO> rows = new ArrayList<>();
        for (BranchDish branchDish : branchMenuService.findByBranch(branch)) {
            int remaining = branchMenuService.remainingQuota(branch, branchDish.getDish(), today);
            rows.add(BranchDishViewDTO.toDto(branchDish, remaining));
        }

        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("branchClosed", branch.getStatus() == BranchStatus.CLOSED);
        model.addAttribute("rows", rows);
        return "staff/menu";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        branchMenuService.toggleAvailable(currentBranch(principal), id);
        redirect.addFlashAttribute("success", "Đã cập nhật tình trạng bán.");
        return "redirect:/staff/menu";
    }

    private Branch currentBranch(Principal principal) {
        return accountService.getByUsername(principal.getName()).getBranch();
    }
}
