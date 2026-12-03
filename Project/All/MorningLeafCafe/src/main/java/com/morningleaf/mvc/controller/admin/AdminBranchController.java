package com.morningleaf.mvc.controller.admin;

import com.morningleaf.mvc.dto.branch.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.BranchDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/branches")
public class AdminBranchController {
    private final BranchService branchService;
    private final AccountService accountService;
    private final ObjectProvider<OrderService> orderServiceProvider;
    private final ObjectProvider<VoucherService> voucherServiceProvider;

    public AdminBranchController(BranchService branchService, AccountService accountService,
                                 ObjectProvider<OrderService> orderServiceProvider,
                                 ObjectProvider<VoucherService> voucherServiceProvider) {
        this.branchService = branchService;
        this.accountService = accountService;
        this.orderServiceProvider = orderServiceProvider;
        this.voucherServiceProvider = voucherServiceProvider;
    }

    @GetMapping
    public String list(Model model) {
        List<Branch> branches = branchService.findAll();
        Map<Integer, Long> activeOrderCounts = new LinkedHashMap<>();
        for (Branch branch : branches) {
            activeOrderCounts.put(branch.getBranchId(), branchService.countActiveOrders(branch));
        }
        model.addAttribute("branches", branches);
        model.addAttribute("activeOrderCounts", activeOrderCounts);
        return "admin/branches";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new BranchDTO());
        populateManagers(model, null);
        return "admin/branch-form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") BranchDTO form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes redirect) {
        form.setBranchId(null);
        return save(form, result, principal, model, redirect, null);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        Branch branch = branchService.getById(id);
        model.addAttribute("form", branchService.toDto(branch));
        populateManagers(model, branch);
        return "admin/branch-form";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, @Valid @ModelAttribute("form") BranchDTO form,
                       BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        Branch branch = branchService.getById(id);
        form.setBranchId(id);
        return save(form, result, principal, model, redirect, branch);
    }

    private String save(BranchDTO form, BindingResult result, Principal principal, Model model,
                        RedirectAttributes redirect, Branch branch) {
        if (!result.hasErrors()) {
            try {
                branchService.save(accountService.getByUsername(principal.getName()), form);
                redirect.addFlashAttribute("success", "Branch saved successfully");
                return "redirect:/admin/branches";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        populateManagers(model, branch);
        return "admin/branch-form";
    }

    @PostMapping("/{id}/pause")
    public String pause(@PathVariable Integer id, RedirectAttributes redirect) {
        branchService.setTemporarilyClosed(id, true);
        redirect.addFlashAttribute("success", "Branch paused");
        return "redirect:/admin/branches";
    }

    @PostMapping("/{id}/resume")
    public String resume(@PathVariable Integer id, RedirectAttributes redirect) {
        branchService.setTemporarilyClosed(id, false);
        redirect.addFlashAttribute("success", "Branch reopened");
        return "redirect:/admin/branches";
    }

    @GetMapping("/{id}/close")
    public String closeForm(@PathVariable Integer id, Model model) {
        BranchCloseDTO form = new BranchCloseDTO();
        form.setBranchId(id);
        model.addAttribute("form", form);
        populateClosePage(model, branchService.getById(id));
        return "admin/branch-close";
    }

    @PostMapping("/{id}/close")
    public String close(@PathVariable Integer id, @Valid @ModelAttribute("form") BranchCloseDTO form,
                        BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setBranchId(id);
        Branch branch = branchService.getById(id);
        if (!result.hasErrors()) {
            try {
                if (form.getStaffTargetBranch() != null) {
                    form.getStaffTargetBranch().values().removeIf(value -> value == null);
                }
                long activeCount = branchService.countActiveOrders(branch);
                if (activeCount > 0 && (orderServiceProvider.getIfAvailable() == null
                        || voucherServiceProvider.getIfAvailable() == null)) {
                    throw new BusinessException("Closing a branch with active orders is not available yet");
                }
                branchService.closeBranch(accountService.getByUsername(principal.getName()), form);
                redirect.addFlashAttribute("success", "Branch permanently closed");
                return "redirect:/admin/branches";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        populateClosePage(model, branch);
        return "admin/branch-close";
    }

    private void populateManagers(Model model, Branch branch) {
        List<Account> managers = new ArrayList<>(accountService.findManagersWithoutBranch());
        if (branch != null && branch.getManager() != null) {
            managers.add(branch.getManager());
        }
        model.addAttribute("managers", managers);
    }

    private void populateClosePage(Model model, Branch branch) {
        long activeCount = branchService.countActiveOrders(branch);
        OrderService orderService = orderServiceProvider.getIfAvailable();
        boolean ordersAvailable = activeCount == 0 || orderService != null;
        List<Order> orders = orderService == null ? List.of() : orderService.findByBranch(branch).stream()
                .filter(order -> order.getStatus().isActive()).toList();
        model.addAttribute("branch", branch);
        model.addAttribute("staff", accountService.findStaffOfBranch(branch));
        model.addAttribute("targetBranches", accountService.findActiveBranches().stream()
                .filter(target -> !target.getBranchId().equals(branch.getBranchId())).toList());
        model.addAttribute("orders", orders);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("ordersAvailable", ordersAvailable);
        model.addAttribute("canClose", branch.getStatus() != BranchStatus.CLOSED && ordersAvailable
                && (activeCount == 0 || voucherServiceProvider.getIfAvailable() != null));
    }
}
