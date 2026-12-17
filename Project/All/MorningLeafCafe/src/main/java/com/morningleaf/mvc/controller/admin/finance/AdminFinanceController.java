package com.morningleaf.mvc.controller.admin.finance;

import com.morningleaf.mvc.dto.finance.request.ReceivingAccountDTO;
import com.morningleaf.mvc.entity.finance.ReceivingAccount;
import com.morningleaf.mvc.entity.finance.ReceivingAccountType;
import com.morningleaf.mvc.entity.finance.Reconciliation;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.finance.FinanceService;
import com.morningleaf.mvc.service.payment.PaymentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;

/** Lecturer feedback 5: money per receiving account, recognized revenue, ledger and daily reconciliation. */
@Controller
@RequestMapping("/admin/finance")
public class AdminFinanceController {

    private final FinanceService financeService;
    private final AccountService accountService;
    private final PaymentService paymentService;

    public AdminFinanceController(FinanceService financeService, AccountService accountService,
                                  PaymentService paymentService) {
        this.paymentService = paymentService;
        this.financeService = financeService;
        this.accountService = accountService;
    }

    @GetMapping
    public String overview(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           @RequestParam(required = false) Integer branchId,
                           Model model) {
        LocalDate today = LocalDate.now();
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(6);
        if (start.isAfter(end)) {
            LocalDate t = start;
            start = end;
            end = t;
        }
        model.addAttribute("summary", financeService.summary(start, end, branchId));
        model.addAttribute("reconciliations", financeService.reconciliations(start, end));
        model.addAttribute("branches", accountService.findActiveBranches());
        model.addAttribute("branchId", branchId);
        model.addAttribute("accounts", financeService.accounts());
        model.addAttribute("today", today);
        model.addAttribute("pendingRefunds", paymentService.findAllPendingRefunds().stream()
                .filter(p -> branchId == null || branchId.equals(p.getOrder().getBranch().getBranchId())).toList());
        return "admin/finance/finance";
    }

    /** Admin pays a waiting refund by bank transfer, e.g. when the branch has closed and its staff are gone. */
    @PostMapping("/refunds/{paymentId}/complete")
    public String completeRefund(@PathVariable Integer paymentId, @RequestParam(required = false) String transactionCode,
                                 Principal principal, RedirectAttributes ra) {
        if (transactionCode == null || transactionCode.isBlank() || transactionCode.trim().length() > 50
                || "CASH".equalsIgnoreCase(transactionCode.trim())) {
            ra.addFlashAttribute("error", "Vui lòng nhập mã giao dịch ngân hàng của khoản hoàn tiền (tối đa 50 ký tự)");
            return "redirect:/admin/finance";
        }
        try {
            paymentService.completeRefund(accountService.getByUsername(principal.getName()), paymentId, transactionCode);
            ra.addFlashAttribute("success", "Khoản hoàn tiền #" + paymentId + " đã hoàn tất");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/finance";
    }

    @PostMapping("/reconcile")
    public String reconcile(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                            @RequestParam Integer accountId,
                            @RequestParam(required = false) BigDecimal actualAmount,
                            @RequestParam(required = false) String note,
                            Principal principal, RedirectAttributes ra) {
        try {
            Reconciliation r = financeService.reconcile(accountService.getByUsername(principal.getName()), day, accountId, actualAmount, note);
            ra.addFlashAttribute(r.getDifference().signum() == 0 ? "success" : "error",
                    r.getDifference().signum() == 0
                            ? "Đã đối soát " + r.getAccount().getAccountName() + " ngày " + day + ": số tiền khớp."
                            : "Đã đối soát " + r.getAccount().getAccountName() + " ngày " + day + ", có chênh lệch. Vui lòng kiểm tra sổ và ghi chú.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        ra.addAttribute("from", day.toString());
        ra.addAttribute("to", day.toString());
        return "redirect:/admin/finance";
    }

    @GetMapping("/accounts")
    public String accounts(@RequestParam(required = false) Integer edit, Model model) {
        ReceivingAccountDTO form = new ReceivingAccountDTO();
        if (edit != null) {
            ReceivingAccount a = financeService.getAccount(edit);
            form.setAccountId(a.getAccountId());
            form.setAccountType(a.getAccountType());
            form.setAccountName(a.getAccountName());
            form.setBankName(a.getBankName());
            form.setAccountNumber(a.getAccountNumber());
            form.setAccountHolder(a.getAccountHolder());
            form.setBranchId(a.getBranch() != null ? a.getBranch().getBranchId() : null);
        }
        return showAccounts(form, model);
    }

    @PostMapping("/accounts")
    public String saveAccount(@Valid @ModelAttribute("form") ReceivingAccountDTO form, BindingResult result,
                              Principal principal, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                ReceivingAccount a = financeService.saveAccount(accountService.getByUsername(principal.getName()), form);
                ra.addFlashAttribute("success", "Account " + a.getAccountName() + " saved");
                return "redirect:/admin/finance/accounts";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Chưa lưu được tài khoản. Vui lòng sửa các ô được đánh dấu bên dưới.");
        }
        return showAccounts(form, model);
    }

    @PostMapping("/accounts/{id}/toggle")
    public String toggle(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        try {
            financeService.toggleAccount(accountService.getByUsername(principal.getName()), id);
            ReceivingAccount a = financeService.getAccount(id);
            ra.addFlashAttribute("success", a.getAccountName() + (a.isActive() ? " đang hoạt động" : " đã tắt"));
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/finance/accounts";
    }

    private String showAccounts(ReceivingAccountDTO form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("accounts", financeService.accounts());
        model.addAttribute("types", ReceivingAccountType.values());
        model.addAttribute("branches", accountService.findActiveBranches());
        return "admin/finance/finance-accounts";
    }
}
