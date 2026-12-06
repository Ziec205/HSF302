package com.morningleaf.mvc.controller.manager;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.report.DashboardService;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** F7 (Manager Dashboard): Branch Manager start page after login (F-BM06). */
@Controller
public class ManagerHomeController {

    private final AccountService accountService;
    private final DashboardService dashboardService;

    public ManagerHomeController(AccountService accountService, DashboardService dashboardService) {
        this.accountService = accountService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/manager")
    public String dashboard(Principal principal, Model model) {
        Account manager = accountService.getByUsername(principal.getName());
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("dash", dashboardService.buildManagerDashboard(manager.getBranch(), today));
        return "manager/index";
    }
}
