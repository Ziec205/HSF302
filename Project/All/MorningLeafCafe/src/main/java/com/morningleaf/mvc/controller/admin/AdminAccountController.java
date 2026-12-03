package com.morningleaf.mvc.controller.admin;

import com.morningleaf.mvc.dto.account.AccountFormDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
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
    public String list(@RequestParam(required = false) Role role, @RequestParam(required = false) String q, Model model) {
        model.addAttribute("accounts", accountService.search(role, q));
        model.addAttribute("roles", Role.values());
        model.addAttribute("selectedRole", role);
        model.addAttribute("q", q);
        model.addAttribute("branches", accountService.findActiveBranches());
        return "admin/accounts";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new AccountFormDTO());
        model.addAttribute("branches", accountService.findBranchesWithoutManager());
        return "admin/account-form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") AccountFormDTO form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes ra) {
        if (form.getBranchId() == null) {
            result.rejectValue("branchId", "required", "Please choose a branch");
        }
        if (!result.hasErrors()) {
            try {
                Account m = accountService.createManager(accountService.getByUsername(principal.getName()), form);
                ra.addFlashAttribute("success", "Manager " + m.getFullName() + " created for " + m.getBranch().getBranchName());
                return "redirect:/admin/accounts";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Could not create manager account. Please fix the highlighted fields below.");
        }
        model.addAttribute("branches", accountService.findBranchesWithoutManager());
        return "admin/account-form";
    }

    @PostMapping("/{id}/lock")
    public String lock(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        accountService.setLocked(accountService.getByUsername(principal.getName()), id, true);
        ra.addFlashAttribute("success", accountService.getById(id).getFullName() + " has been locked");
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        accountService.setLocked(accountService.getByUsername(principal.getName()), id, false);
        ra.addFlashAttribute("success", accountService.getById(id).getFullName() + " has been unlocked");
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/transfer")
    public String transfer(@PathVariable Integer id, @RequestParam Integer branchId, Principal principal, RedirectAttributes ra) {
        accountService.transferStaff(accountService.getByUsername(principal.getName()), id, branchId);
        Account staff = accountService.getById(id);
        ra.addFlashAttribute("success", staff.getFullName() + " now works at " + staff.getBranch().getBranchName());
        return "redirect:/admin/accounts?role=STAFF";
    }
}
