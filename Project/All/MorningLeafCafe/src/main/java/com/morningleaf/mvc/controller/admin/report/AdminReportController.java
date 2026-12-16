package com.morningleaf.mvc.controller.admin.report;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.report.ReportService;
import java.time.LocalDate;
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

        Branch branch = branchId != null ? branchService.getById(branchId) : null;
        model.addAttribute("report", reportService.build(branch, start, end));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("today", today);
        model.addAttribute("isManagerView", false);
        model.addAttribute("reportAction", "/admin/reports");
        return "admin/report/reports";
    }
}
