package com.morningleaf.mvc.controller.manager.staff;

import com.morningleaf.mvc.dto.account.request.AccountFormDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** V9: Manager manages staff of own branch and reviews flagged customers (BR02, BR03, F-BM01, F-BM05, S5, S8). */
@Controller
@RequestMapping("/manager")
public class ManagerStaffController {

    private final AccountService accountService;

    public ManagerStaffController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/staff")
    public String staff(Principal principal, Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new AccountFormDTO());
        }
        return showStaff(currentManager(principal), model);
    }

    @PostMapping("/staff")
    public String createStaff(@Valid @ModelAttribute("form") AccountFormDTO form, BindingResult result,
                              Principal principal, Model model, RedirectAttributes ra) {
        Account manager = currentManager(principal);
        if (result.hasErrors()) {
            model.addAttribute("error", "Could not create staff. Please fix the highlighted fields.");
            return showStaff(manager, model);
        }
        try {
            Account s = accountService.createStaff(manager, form);
            ra.addFlashAttribute("success", s.getFullName() + " was added to " + manager.getBranch().getBranchName());
            return "redirect:/manager/staff";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showStaff(manager, model);
        }
    }

    @PostMapping("/staff/{id}/lock")
    public String lockStaff(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        return setLocked(id, true, principal, ra, "/manager/staff");
    }

    @PostMapping("/staff/{id}/unlock")
    public String unlockStaff(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        return setLocked(id, false, principal, ra, "/manager/staff");
    }

    @GetMapping("/flagged")
    public String flagged(Model model) {
        model.addAttribute("customers", accountService.findFlaggedCustomers());
        return "manager/people/flagged";
    }

    @PostMapping("/flagged/{id}/lock")
    public String lockCustomer(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        return setLocked(id, true, principal, ra, "/manager/flagged");
    }

    @PostMapping("/flagged/{id}/unlock")
    public String unlockCustomer(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        return setLocked(id, false, principal, ra, "/manager/flagged");
    }

    private String showStaff(Account manager, Model model) {
        model.addAttribute("branch", manager.getBranch());
        model.addAttribute("staffList", manager.getBranch() == null ? List.of() : accountService.findStaffOfBranch(manager.getBranch()));
        return "manager/people/staff";
    }

    private String setLocked(Integer id, boolean locked, Principal principal, RedirectAttributes ra, String back) {
        accountService.setLocked(currentManager(principal), id, locked);
        ra.addFlashAttribute("success", accountService.getById(id).getFullName() + (locked ? " has been locked" : " has been unlocked"));
        return "redirect:" + back;
    }

    private Account currentManager(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
