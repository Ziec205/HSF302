package com.morningleaf.mvc.controller.admin.voucher;

import com.morningleaf.mvc.dto.voucher.request.IssueVoucherDTO;
import com.morningleaf.mvc.dto.voucher.request.VoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.voucher.CustomerVoucher;
import com.morningleaf.mvc.entity.voucher.DiscountType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.entity.voucher.VoucherType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.menu.DishService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import jakarta.validation.Valid;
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
import java.util.List;
import java.util.Locale;

/** V10: Admin manages vouchers - list / filter, create / edit, turn on / off, issue PERSONAL vouchers (BR29-BR31, BR33). */
@Controller
@RequestMapping("/admin/vouchers")
public class AdminVoucherController {

    private final VoucherService voucherService;
    private final AccountService accountService;
    private final DishService dishService;

    public AdminVoucherController(VoucherService voucherService, AccountService accountService, DishService dishService) {
        this.voucherService = voucherService;
        this.accountService = accountService;
        this.dishService = dishService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) VoucherType type,
                       @RequestParam(required = false) String q, Model model) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Voucher> vouchers = voucherService.findAll().stream()
                .filter(v -> type == null || v.getVoucherType() == type)
                .filter(v -> keyword.isEmpty()
                        || v.getCode().toLowerCase(Locale.ROOT).contains(keyword)
                        || v.getVoucherName().toLowerCase(Locale.ROOT).contains(keyword))
                .toList();
        model.addAttribute("vouchers", vouchers);
        model.addAttribute("types", VoucherType.values());
        model.addAttribute("selectedType", type);
        model.addAttribute("q", q);
        return "admin/voucher/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes ra) {
        voucherService.toggleActive(id);
        Voucher v = voucherService.getById(id);
        ra.addFlashAttribute("success", "Voucher " + v.getCode() + (v.isActive() ? " is now active" : " has been turned off"));
        return "redirect:/admin/vouchers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        VoucherDTO form = new VoucherDTO();
        form.setVoucherType(VoucherType.PUBLIC);
        form.setDiscountType(DiscountType.PERCENT);
        return showForm(form, model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        return showForm(voucherService.toDto(voucherService.getById(id)), model);
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") VoucherDTO form, BindingResult result,
                       Principal principal, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                Voucher v = voucherService.save(accountService.getByUsername(principal.getName()), form);
                ra.addFlashAttribute("success", "Voucher " + v.getCode() + (form.getVoucherId() == null ? " created" : " saved"));
                return "redirect:/admin/vouchers";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Could not save the voucher. Please fix the highlighted fields below.");
        }
        return showForm(form, model);
    }

    private String showForm(VoucherDTO form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("types", VoucherType.values());
        model.addAttribute("purposes", VoucherPurpose.values());
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("branches", accountService.findActiveBranches());
        model.addAttribute("dishes", dishService.findActive());
        return "admin/voucher/voucher-form";
    }

    @GetMapping("/issue")
    public String issueForm(@RequestParam(required = false) Integer voucherId,
                            @RequestParam(required = false) String q, Model model) {
        IssueVoucherDTO form = new IssueVoucherDTO();
        form.setVoucherId(voucherId);
        return showIssueForm(form, q, model);
    }

    @PostMapping("/issue")
    public String issue(@Valid @ModelAttribute("form") IssueVoucherDTO form, BindingResult result,
                        @RequestParam(required = false) String q,
                        Principal principal, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                List<CustomerVoucher> issued = voucherService.issue(accountService.getByUsername(principal.getName()), form);
                Voucher v = voucherService.getById(form.getVoucherId());
                ra.addFlashAttribute("success", "Voucher " + v.getCode() + " issued to " + issued.size() + " customer(s)");
                return "redirect:/admin/vouchers";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Please choose a voucher and at least one customer.");
        }
        return showIssueForm(form, q, model);
    }

    private String showIssueForm(IssueVoucherDTO form, String q, Model model) {
        List<Voucher> personal = voucherService.findAll().stream()
                .filter(v -> v.getVoucherType() == VoucherType.PERSONAL && v.isActive())
                .toList();
        // Active registered customers only; the shared walk-in account cannot hold vouchers.
        List<Account> customers = accountService.search(Role.CUSTOMER, q).stream()
                .filter(a -> !a.isWalkInGuest() && !a.isLocked())
                .toList();
        model.addAttribute("form", form);
        model.addAttribute("vouchers", personal);
        model.addAttribute("customers", customers);
        model.addAttribute("q", q);
        return "admin/voucher/voucher-issue";
    }
}
