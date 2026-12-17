package com.morningleaf.mvc.controller.manager.dashboard;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.report.DashboardService;
import com.morningleaf.mvc.service.report.ReportService;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** F7 (Manager Dashboard & Reports): Branch Manager start page and branch report (F-BM06). */
@Controller
public class ManagerHomeController {

    private final AccountService accountService;
    private final DashboardService dashboardService;
    private final ReportService reportService;

    public ManagerHomeController(AccountService accountService,
                                 DashboardService dashboardService,
                                 ReportService reportService) {
        this.accountService = accountService;
        this.dashboardService = dashboardService;
        this.reportService = reportService;
    }

    @GetMapping("/manager")
    public String dashboard(Principal principal, Model model) {
        Account manager = accountService.getByUsername(principal.getName());
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("dash", dashboardService.buildManagerDashboard(manager.getBranch(), today));
        return "manager/index";
    }

    @GetMapping("/manager/reports")
    public String reports(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Principal principal,
            Model model) {
        Account manager = accountService.getByUsername(principal.getName());
        LocalDate today = LocalDate.now();
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(6);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        model.addAttribute("report", reportService.build(manager.getBranch(), start, end));
        model.addAttribute("branches", List.of());
        model.addAttribute("selectedBranchId", manager.getBranch() != null ? manager.getBranch().getBranchId() : null);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("today", today);
        model.addAttribute("isManagerView", true);
        model.addAttribute("reportAction", "/manager/reports");
        return "admin/report/reports";
    }
}
