package com.morningleaf.mvc.controller.admin.setting;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.setting.request.BusinessSettingsDTO;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.setting.SettingService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Admin changes business settings (deposit, prepay limit, bulk rules, limits) to fit the business. */
@Controller
@RequestMapping("/admin/settings")
public class AdminSettingsController {

    private final SettingService settingService;
    private final AccountService accountService;
    private final AppSettings appSettings;

    public AdminSettingsController(SettingService settingService, AccountService accountService, AppSettings appSettings) {
        this.settingService = settingService;
        this.accountService = accountService;
        this.appSettings = appSettings;
    }

    @GetMapping
    public String form(Model model) {
        return show(settingService.currentBusinessSettings(appSettings.fileDefaults()), model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") BusinessSettingsDTO form, BindingResult result,
                       Principal principal, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                settingService.updateBusinessSettings(accountService.getByUsername(principal.getName()), form);
                ra.addFlashAttribute("success", "Business settings saved. They apply to orders placed from now on.");
                return "redirect:/admin/settings";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Could not save the settings. Please fix the highlighted fields below.");
        }
        return show(form, model);
    }

    private String show(BusinessSettingsDTO form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("updatedAt", settingService.lastUpdatedAt());
        model.addAttribute("updatedBy", settingService.lastUpdatedBy());
        return "admin/setting/settings";
    }
}
