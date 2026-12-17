package com.morningleaf.mvc.controller.admin.account;

import com.morningleaf.mvc.dto.account.request.AccountFormDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.dao.DataIntegrityViolationException;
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

/** V8: Admin manages accounts - list / filter, create Manager, lock / unlock, transfer staff (BR01, BR03, BR04, BR27). */
@Controller
@RequestMapping("/admin/accounts")
public class AdminAccountController {

    private final AccountService accountService;

    public AdminAccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Role role, @RequestParam(required = false) String q,
                       Principal principal, Model model) {
        java.util.List<Account> accounts = accountService.search(role, q);
        long activeCount = accounts.stream().filter(a -> !a.isLocked()).count();
        long lockedCount = accounts.size() - activeCount;
        long staffMgrCount = accounts.stream()
                .filter(a -> a.getRole() == Role.MANAGER || a.getRole() == Role.STAFF)
                .count();
        model.addAttribute("accounts", accounts);
        model.addAttribute("totalCount", accounts.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("lockedCount", lockedCount);
        model.addAttribute("staffMgrCount", staffMgrCount);
        model.addAttribute("roles", Role.values());
        model.addAttribute("selectedRole", role);
        model.addAttribute("q", q);
        model.addAttribute("branches", accountService.findActiveBranches());
        model.addAttribute("currentUsername", principal != null ? principal.getName() : "");
        return "admin/account/accounts";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new AccountFormDTO());
        model.addAttribute("branches", accountService.findBranchesWithoutManager());
        return "admin/account/account-form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") AccountFormDTO form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes ra) {
        if (form.getBranchId() == null) {
            result.rejectValue("branchId", "required", "Vui lòng chọn chi nhánh");
        }
        if (!result.hasErrors()) {
            try {
                Account m = accountService.createManager(accountService.getByUsername(principal.getName()), form);
                ra.addFlashAttribute("success", "Đã tạo quản lý " + m.getFullName() + " cho chi nhánh " + m.getBranch().getBranchName());
                return "redirect:/admin/accounts";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Chưa tạo được tài khoản quản lý. Vui lòng sửa các ô được đánh dấu bên dưới.");
        }
        model.addAttribute("branches", accountService.findBranchesWithoutManager());
        return "admin/account/account-form";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Integer id,
                         @RequestParam String fullName,
                         @RequestParam String email,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String address,
                         @RequestParam(required = false) String newPassword,
                         Principal principal, RedirectAttributes ra) {
        try {
            Account updated = accountService.adminUpdateAccount(
                    accountService.getByUsername(principal.getName()),
                    id, fullName, email, phone, address, newPassword);
            ra.addFlashAttribute("success", "Đã cập nhật thông tin tài khoản " + updated.getFullName());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/lock")
    public String lock(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        try {
            accountService.setLocked(accountService.getByUsername(principal.getName()), id, true);
            ra.addFlashAttribute("success", "Đã khóa tài khoản " + accountService.getById(id).getFullName());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        try {
            accountService.setLocked(accountService.getByUsername(principal.getName()), id, false);
            ra.addFlashAttribute("success", "Đã mở khóa tài khoản " + accountService.getById(id).getFullName());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        try {
            String name = accountService.getById(id).getFullName();
            accountService.deleteAccount(accountService.getByUsername(principal.getName()), id);
            ra.addFlashAttribute("success", "Đã xóa tài khoản " + name);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("error", "Không thể xóa tài khoản này vì đã có dữ liệu đơn hàng hoặc giao dịch liên quan. Vui lòng dùng chức năng Khóa tài khoản.");
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/transfer")
    public String transfer(@PathVariable Integer id, @RequestParam Integer branchId, Principal principal, RedirectAttributes ra) {
        try {
            accountService.transferStaff(accountService.getByUsername(principal.getName()), id, branchId);
            Account staff = accountService.getById(id);
            ra.addFlashAttribute("success", "Đã điều chuyển " + staff.getFullName() + " sang chi nhánh " + staff.getBranch().getBranchName());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/accounts?role=STAFF";
    }
}
