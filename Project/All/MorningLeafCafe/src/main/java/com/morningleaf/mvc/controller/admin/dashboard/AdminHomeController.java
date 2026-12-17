package com.morningleaf.mvc.controller.admin.dashboard;

import com.morningleaf.mvc.service.report.DashboardService;
import com.morningleaf.mvc.service.report.ReportService;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** V12: Admin start page after login (F-AD07). */
@Controller
public class AdminHomeController {

    private final DashboardService dashboardService;
    private final ReportService reportService;

    public AdminHomeController(DashboardService dashboardService, ReportService reportService) {
        this.dashboardService = dashboardService;
        this.reportService = reportService;
    }

    @GetMapping("/admin")
    public String dashboard(@RequestParam(name = "days", defaultValue = "7") int days, Model model) {
        int periodDays = (days == 14 || days == 30) ? days : 7;
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(periodDays - 1L);
        model.addAttribute("today", today);
        model.addAttribute("from", from);
        model.addAttribute("days", periodDays);
        model.addAttribute("dash", dashboardService.buildAdminDashboard(today));
        model.addAttribute("report", reportService.build(null, from, today));
        return "admin/dashboard/index";
    }
}
