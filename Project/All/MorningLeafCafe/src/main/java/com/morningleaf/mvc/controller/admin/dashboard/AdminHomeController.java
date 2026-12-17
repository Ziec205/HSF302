package com.morningleaf.mvc.controller.admin.dashboard;

import com.morningleaf.mvc.service.report.DashboardService;
import com.morningleaf.mvc.service.report.ReportService;
import java.time.LocalDate;
import java.time.YearMonth;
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
    public String dashboard(@RequestParam(name = "period", defaultValue = "7d") String period, Model model) {
        LocalDate today = LocalDate.now();
        String normalizedPeriod = period != null ? period.trim().toLowerCase() : "7d";
        LocalDate from;
        LocalDate to;
        String periodLabel;
        switch (normalizedPeriod) {
            case "today" -> {
                from = today;
                to = today;
                periodLabel = "Hôm nay";
            }
            case "yesterday" -> {
                from = today.minusDays(1);
                to = today.minusDays(1);
                periodLabel = "Hôm qua";
            }
            case "this_month" -> {
                from = today.withDayOfMonth(1);
                to = today;
                periodLabel = "Tháng này";
            }
            case "last_month" -> {
                YearMonth lastMonth = YearMonth.from(today).minusMonths(1);
                from = lastMonth.atDay(1);
                to = lastMonth.atEndOfMonth();
                periodLabel = "Tháng trước";
            }
            default -> {
                normalizedPeriod = "7d";
                from = today.minusDays(6);
                to = today;
                periodLabel = "7 ngày qua";
            }
        }
        model.addAttribute("today", today);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("period", normalizedPeriod);
        model.addAttribute("periodLabel", periodLabel);
        model.addAttribute("dash", dashboardService.buildAdminDashboard(today));
        model.addAttribute("report", reportService.build(null, from, to));
        return "admin/dashboard/index";
    }
}
