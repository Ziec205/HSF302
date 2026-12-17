package com.morningleaf.mvc.controller.manager.menu;

import com.morningleaf.mvc.dto.menu.response.BranchDishViewDTO;
import com.morningleaf.mvc.dto.menu.request.BranchMenuDTO;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/manager/menu")
public class ManagerMenuController {
    private final AccountService accountService;
    private final BranchMenuService branchMenuService;

    public ManagerMenuController(AccountService accountService, BranchMenuService branchMenuService) {
        this.accountService = accountService;
        this.branchMenuService = branchMenuService;
    }

    @GetMapping
    public String list(Principal principal, Model model) {
        Branch branch = currentBranch(principal);
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "manager/menu/items";
        }

        LocalDate today = LocalDate.now();
        List<BranchDishViewDTO> rows = new ArrayList<>();
        for (BranchDish branchDish : branchMenuService.findByBranch(branch)) {
            int remaining = branchMenuService.remainingQuota(branch, branchDish.getDish(), today);
            rows.add(BranchDishViewDTO.toDto(branchDish, remaining));
        }

        List<BranchDishViewDTO> addable = new ArrayList<>();
        for (Dish dish : branchMenuService.findAddableDishes(branch)) {
            addable.add(BranchDishViewDTO.fromDish(dish));
        }

        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("branchClosed", branch.getStatus() == BranchStatus.CLOSED);
        model.addAttribute("rows", rows);
        model.addAttribute("addable", addable);
        model.addAttribute("form", new BranchMenuDTO());
        return "manager/menu/items";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") BranchMenuDTO form, BindingResult result, Principal principal,
                       RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", "Vui lòng chọn món và số phần mỗi ngày từ 0 đến 1000.");
            return "redirect:/manager/menu";
        }
        branchMenuService.saveEntry(currentBranch(principal), form);
        redirect.addFlashAttribute("success", "Đã cập nhật thực đơn.");
        return "redirect:/manager/menu";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        branchMenuService.toggleAvailable(currentBranch(principal), id);
        redirect.addFlashAttribute("success", "Đã cập nhật tình trạng bán.");
        return "redirect:/manager/menu";
    }

    @PostMapping("/{id}/remove")
    public String remove(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        branchMenuService.removeEntry(currentBranch(principal), id);
        redirect.addFlashAttribute("success", "Đã xóa món khỏi thực đơn chi nhánh.");
        return "redirect:/manager/menu";
    }

    private Branch currentBranch(Principal principal) {
        return accountService.getByUsername(principal.getName()).getBranch();
    }
}
