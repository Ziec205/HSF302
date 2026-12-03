package com.morningleaf.mvc.controller.admin;

import com.morningleaf.mvc.service.report.DashboardService;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** V12: Admin start page after login (F-AD07). */
@Controller
public class AdminHomeController {

    private final DashboardService dashboardService;

    public AdminHomeController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("dash", dashboardService.buildAdminDashboard(today));
        return "admin/index";
    }
}
