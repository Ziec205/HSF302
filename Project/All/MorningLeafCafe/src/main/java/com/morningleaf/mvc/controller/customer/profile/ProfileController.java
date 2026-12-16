package com.morningleaf.mvc.controller.customer.profile;

import com.morningleaf.mvc.dto.account.request.PasswordDTO;
import com.morningleaf.mvc.dto.account.request.ProfileDTO;
import com.morningleaf.mvc.dto.account.response.ProfileViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.order.RecurringOrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F11: Personal profile hub with separated Personal Info and Password & Security tabs (F-C02). */
@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final AccountService accountService;
    private final RecurringOrderService recurringOrderService;

    public ProfileController(AccountService accountService, RecurringOrderService recurringOrderService) {
        this.accountService = accountService;
        this.recurringOrderService = recurringOrderService;
    }

    @GetMapping
    public String profilePage(
            @RequestParam(name = "tab", defaultValue = "info") String tab,
            Authentication authentication,
            Model model) {
        Account account = accountService.getByUsername(authentication.getName());
        ProfileViewDTO profile = accountService.getProfileView(authentication.getName());
        populateModel(account, profile, normalizeTab(tab), model);
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", ProfileDTO.toDto(profile));
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordDTO());
        }
        return "customer/account/profile";
    }

    @PostMapping
    public String updateProfile(
            @Valid @ModelAttribute("profileForm") ProfileDTO profileForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        Account account = accountService.getByUsername(authentication.getName());
        ProfileViewDTO profile = accountService.getProfileView(authentication.getName());
        if (bindingResult.hasErrors()) {
            populateModel(account, profile, "info", model);
            model.addAttribute("passwordForm", new PasswordDTO());
            return "customer/account/profile";
        }
        try {
            boolean wasMissingPhone = account.getPhone() == null || account.getPhone().isBlank();
            accountService.updateProfile(account, profileForm);
            if (wasMissingPhone) {
                redirectAttributes.addFlashAttribute("success", "Your phone number has been saved! Your profile is now complete.");
                if (account.getRole() == Role.CUSTOMER) {
                    return "redirect:/";
                }
            } else {
                redirectAttributes.addFlashAttribute("success", "Your personal information has been updated.");
            }
            return "redirect:/profile?tab=info";
        } catch (BusinessException ex) {
            populateModel(account, profile, "info", model);
            model.addAttribute("passwordForm", new PasswordDTO());
            model.addAttribute("error", ex.getMessage());
            return "customer/account/profile";
        }
    }

    @PostMapping("/password")
    public String changePassword(
            @Valid @ModelAttribute("passwordForm") PasswordDTO passwordForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        Account account = accountService.getByUsername(authentication.getName());
        ProfileViewDTO profile = accountService.getProfileView(authentication.getName());
        if (bindingResult.hasErrors()) {
            populateModel(account, profile, "security", model);
            model.addAttribute("profileForm", ProfileDTO.toDto(profile));
            return "customer/account/profile";
        }
        try {
            accountService.changePassword(account, passwordForm);
            redirectAttributes.addFlashAttribute("success", "Your password has been updated.");
            return "redirect:/profile?tab=security";
        } catch (BusinessException ex) {
            populateModel(account, profile, "security", model);
            model.addAttribute("profileForm", ProfileDTO.toDto(profile));
            model.addAttribute("error", ex.getMessage());
            return "customer/account/profile";
        }
    }

    private void populateModel(Account account, ProfileViewDTO profile, String activeTab, Model model) {
        model.addAttribute("profile", profile);
        model.addAttribute("activeTab", activeTab);
        int recurringCount = account.getRole() == Role.CUSTOMER
                ? (int) recurringOrderService.findByCustomer(account).stream().filter(r -> r.isActive()).count()
                : 0;
        model.addAttribute("recurringPlanCount", recurringCount);
    }

    private String normalizeTab(String tab) {
        return "security".equalsIgnoreCase(tab) ? "security" : "info";
    }
}
