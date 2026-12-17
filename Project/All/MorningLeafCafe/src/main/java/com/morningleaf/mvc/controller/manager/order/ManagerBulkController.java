package com.morningleaf.mvc.controller.manager.order;

import com.morningleaf.mvc.dto.order.response.StaffOrderViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.RejectReason;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/** F5: Branch Manager approves or rejects BULK orders awaiting approval (F-BM04, BR21). */
@Controller
@RequestMapping("/manager/bulk")
public class ManagerBulkController {

    private final AccountService accountService;
    private final OrderService orderService;

    public ManagerBulkController(AccountService accountService, OrderService orderService) {
        this.accountService = accountService;
        this.orderService = orderService;
    }

    @GetMapping
    public String pendingBulk(Principal principal, Model model) {
        Account manager = accountService.getByUsername(principal.getName());
        Branch branch = manager.getBranch();
        model.addAttribute("noBranch", branch == null);
        model.addAttribute("branchName", branch != null ? branch.getBranchName() : null);

        if (branch == null) {
            model.addAttribute("orders", List.of());
            return "manager/bulk";
        }
        List<StaffOrderViewDTO> orders = orderService.findPendingBulk(branch).stream()
                .map(o -> StaffOrderViewDTO.toDto(o, orderService.isLate(o)))
                .toList();
        model.addAttribute("orders", orders);
        model.addAttribute("rejectReasons", RejectReason.values());
        return "manager/bulk";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        Account manager = accountService.getByUsername(principal.getName());
        orderService.approveBulk(manager, id);
        ra.addFlashAttribute("success", "Đơn số lượng lớn #" + id + " đã được duyệt.");
        return "redirect:/manager/bulk";
    }

    @PostMapping("/{id}/reject")
    public String reject(
            @PathVariable Integer id,
            @RequestParam(name = "rejectReasonCode", required = false) RejectReason reasonCode,
            @RequestParam(name = "reason", required = false) String note,
            Principal principal,
            RedirectAttributes ra) {
        Account manager = accountService.getByUsername(principal.getName());
        boolean voucherIssued = orderService.rejectBulk(manager, id, reasonCode, note);
        ra.addFlashAttribute("success", "Đơn số lượng lớn #" + id + " đã bị từ chối. Đã tạo yêu cầu hoàn cọc"
                + (voucherIssued ? " và tặng voucher đền bù." : ", không tặng voucher."));
        return "redirect:/manager/bulk";
    }
}
