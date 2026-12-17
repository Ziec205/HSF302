package com.morningleaf.mvc.controller.manager.dashboard;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.report.DashboardService;
import com.morningleaf.mvc.service.report.ReportService;
import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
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
    public String dashboard(@RequestParam(name = "period", defaultValue = "7d") String period,
                            Principal principal,
                            Model model) {
        Account manager = accountService.getByUsername(principal.getName());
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
        model.addAttribute("dash", dashboardService.buildManagerDashboard(manager.getBranch(), today));
        model.addAttribute("report", manager.getBranch() != null
                ? reportService.build(manager.getBranch(), from, to)
                : null);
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
        YearMonth lastMonth = YearMonth.from(today).minusMonths(1);
        LocalDate lastMonthStart = lastMonth.atDay(1);
        LocalDate lastMonthEnd = lastMonth.atEndOfMonth();
        String activePeriod = resolveReportPeriod(start, end, today, lastMonthStart, lastMonthEnd);
        model.addAttribute("report", reportService.build(manager.getBranch(), start, end));
        model.addAttribute("branches", List.of());
        model.addAttribute("selectedBranchId", manager.getBranch() != null ? manager.getBranch().getBranchId() : null);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("today", today);
        model.addAttribute("lastMonthStart", lastMonthStart);
        model.addAttribute("lastMonthEnd", lastMonthEnd);
        model.addAttribute("activePeriod", activePeriod);
        model.addAttribute("activePeriodLabel", reportPeriodLabel(activePeriod));
        model.addAttribute("isManagerView", true);
        model.addAttribute("reportAction", "/manager/reports");
        return "admin/report/reports";
    }

    private static String resolveReportPeriod(LocalDate start, LocalDate end, LocalDate today,
                                              LocalDate lastMonthStart, LocalDate lastMonthEnd) {
        if (start.equals(today) && end.equals(today)) {
            return "today";
        }
        LocalDate yesterday = today.minusDays(1);
        if (start.equals(yesterday) && end.equals(yesterday)) {
            return "yesterday";
        }
        if (start.equals(today.minusDays(6)) && end.equals(today)) {
            return "7d";
        }
        if (start.equals(today.withDayOfMonth(1)) && end.equals(today)) {
            return "this_month";
        }
        if (start.equals(lastMonthStart) && end.equals(lastMonthEnd)) {
            return "last_month";
        }
        return "custom";
    }

    private static String reportPeriodLabel(String activePeriod) {
        return switch (activePeriod) {
            case "today" -> "Hôm nay";
            case "yesterday" -> "Hôm qua";
            case "7d" -> "7 ngày qua";
            case "this_month" -> "Tháng này";
            case "last_month" -> "Tháng trước";
            default -> "Tùy chọn";
        };
    }
}
