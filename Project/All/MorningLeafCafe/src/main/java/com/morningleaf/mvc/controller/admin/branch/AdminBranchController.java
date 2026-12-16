package com.morningleaf.mvc.controller.admin.branch;

import com.morningleaf.mvc.dto.branch.response.BranchCancelOrdersResult;
import com.morningleaf.mvc.dto.branch.request.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.request.BranchDTO;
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
import org.springframework.web.bind.annotation.RequestParam;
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
        return "admin/branch/branches";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new BranchDTO());
        populateManagers(model, null);
        return "admin/branch/branch-form";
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
        return "admin/branch/branch-form";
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
        return "admin/branch/branch-form";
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
    public String closeForm(@PathVariable Integer id,
                            @RequestParam(required = false) Integer step,
                            Model model) {
        BranchCloseDTO form = new BranchCloseDTO();
        form.setBranchId(id);
        model.addAttribute("form", form);
        populateClosePage(model, branchService.getById(id), step);
        return "admin/branch/branch-close";
    }

    @PostMapping("/{id}/close/pause")
    public String pauseForClose(@PathVariable Integer id, RedirectAttributes redirect) {
        try {
            branchService.setTemporarilyClosed(id, true);
            redirect.addFlashAttribute("success", "Branch is now temporarily paused. New orders are blocked.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/branches/" + id + "/close?step=2";
    }

    @PostMapping("/{id}/close/cancel-orders")
    public String cancelOpenOrders(@PathVariable Integer id,
                                   @RequestParam(value = "cancelReason", required = false) String cancelReason,
                                   Principal principal, RedirectAttributes redirect) {
        try {
            BranchCancelOrdersResult res = branchService.cancelOpenOrdersForClose(
                    accountService.getByUsername(principal.getName()), id, cancelReason);
            if (res.getCancelledCount() > 0 && res.getRemainingDeliveryCount() > 0) {
                redirect.addFlashAttribute("info",
                        "Cancelled " + res.getCancelledCount()
                                + " open order(s) with refund requests and compensation vouchers. "
                                + res.getRemainingDeliveryCount()
                                + " order(s) are currently out for delivery and must be completed or marked delivery failed by staff before closing.");
            } else if (res.getCancelledCount() > 0) {
                redirect.addFlashAttribute("success",
                        "Đã hủy " + res.getCancelledCount()
                                + " đơn đang mở, tạo yêu cầu hoàn tiền, cấp voucher bù và kích hoạt gửi email thông báo tới khách hàng. Bạn có thể chuyển sang Bước 3.");
            } else if (res.getRemainingDeliveryCount() > 0) {
                redirect.addFlashAttribute("info",
                        "No in-store orders to cancel. " + res.getRemainingDeliveryCount()
                                + " order(s) are out for delivery and must be finished by staff before closing.");
            } else {
                redirect.addFlashAttribute("info", "There are no open orders to cancel.");
            }
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/branches/" + id + "/close?step=2";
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
                branchService.closeBranch(accountService.getByUsername(principal.getName()), form);
                redirect.addFlashAttribute("success",
                        "Đã đóng cửa chi nhánh và kích hoạt gửi email thông báo tới nhân sự cùng khách hàng bị ảnh hưởng. Tài khoản chưa điều chuyển đã bị khóa và sẽ tự động xóa sau 7 ngày (có thể khôi phục trong 7 ngày).");
                return "redirect:/admin/branches";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        populateClosePage(model, branch, 3);
        return "admin/branch/branch-close";
    }

    @PostMapping("/{id}/restore")
    public String restore(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            Branch branch = branchService.getById(id);
            branchService.restoreBranch(accountService.getByUsername(principal.getName()), id);
            redirect.addFlashAttribute("success",
                    "Đã khôi phục chi nhánh " + branch.getBranchName()
                            + " về trạng thái Tạm đóng cửa, mở khóa tài khoản nhân sự liên quan và kích hoạt gửi email thông báo.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/branches";
    }

    private void populateManagers(Model model, Branch branch) {
        List<Account> managers = new ArrayList<>(accountService.findManagersWithoutBranch());
        if (branch != null && branch.getManager() != null) {
            managers.add(branch.getManager());
        }
        model.addAttribute("managers", managers);
    }

    private void populateClosePage(Model model, Branch branch, Integer requestedStep) {
        long activeCount = branchService.countActiveOrders(branch);
        OrderService orderService = orderServiceProvider.getIfAvailable();
        boolean ordersAvailable = activeCount == 0 || orderService != null;
        List<Order> orders = orderService == null ? List.of() : orderService.findByBranch(branch).stream()
                .filter(order -> order.getStatus().isActive()).toList();
        long outForDeliveryCount = 0;
        long cancellableCount = orders.size();
        boolean isPaused = branch.getStatus() == BranchStatus.TEMPORARILY_CLOSED;
        boolean isClosed = branch.getStatus() == BranchStatus.CLOSED;
        boolean servicesReady = orderService != null && voucherServiceProvider.getIfAvailable() != null;
        boolean canClose = isPaused && activeCount == 0;

        int currentStep;
        if (isClosed) {
            currentStep = 0;
        } else if (!isPaused) {
            currentStep = 1;
        } else if (requestedStep != null && requestedStep == 3 && canClose) {
            currentStep = 3;
        } else {
            currentStep = 2;
        }

        model.addAttribute("branch", branch);
        model.addAttribute("staff", accountService.findStaffOfBranch(branch));
        model.addAttribute("targetBranches", accountService.findActiveBranches().stream()
                .filter(target -> !target.getBranchId().equals(branch.getBranchId())).toList());
        model.addAttribute("orders", orders);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("cancellableCount", cancellableCount);
        model.addAttribute("outForDeliveryCount", outForDeliveryCount);
        model.addAttribute("ordersAvailable", ordersAvailable);
        model.addAttribute("isPaused", isPaused);
        model.addAttribute("isClosed", isClosed);
        model.addAttribute("canCancelOrders", isPaused && cancellableCount > 0 && servicesReady);
        model.addAttribute("canClose", canClose);
        model.addAttribute("currentStep", currentStep);
    }
}
