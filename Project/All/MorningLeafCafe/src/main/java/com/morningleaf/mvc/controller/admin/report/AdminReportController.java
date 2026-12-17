package com.morningleaf.mvc.controller.admin.report;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.report.ReportService;
import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** F7: Admin revenue, order, and branch comparison reports (F-AD07). */
@Controller
@RequestMapping("/admin/reports")
public class AdminReportController {

    private final ReportService reportService;
    private final BranchService branchService;

    public AdminReportController(ReportService reportService, BranchService branchService) {
        this.reportService = reportService;
        this.branchService = branchService;
    }

    @GetMapping
    public String reports(
            @RequestParam(name = "branchId", required = false) Integer branchId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model) {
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

        Branch branch = branchId != null ? branchService.getById(branchId) : null;
        model.addAttribute("report", reportService.build(branch, start, end));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("today", today);
        model.addAttribute("lastMonthStart", lastMonthStart);
        model.addAttribute("lastMonthEnd", lastMonthEnd);
        model.addAttribute("activePeriod", activePeriod);
        model.addAttribute("activePeriodLabel", reportPeriodLabel(activePeriod));
        model.addAttribute("isManagerView", false);
        model.addAttribute("reportAction", "/admin/reports");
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
