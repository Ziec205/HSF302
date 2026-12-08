package com.morningleaf.mvc.controller.customer;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.BranchDTO;
import com.morningleaf.mvc.dto.menu.MenuEntryView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
public class MenuController {
    private static final String TAB_ALL = "ALL";
    private static final List<String> TABS = List.of("ALL", "FOOD", "DRINK", "COMBO");

    private final BranchService branchService;
    private final BranchMenuService branchMenuService;
    private final AppSettings appSettings;

    public MenuController(BranchService branchService, BranchMenuService branchMenuService, AppSettings appSettings) {
        this.branchService = branchService;
        this.branchMenuService = branchMenuService;
        this.appSettings = appSettings;
    }

    @GetMapping("/menu")
    public String menu(@RequestParam(required = false) Integer branchId,
                       @RequestParam(required = false) String tab,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       Model model) {

        List<BranchDTO> openBranches = new ArrayList<>();
        for (Branch branch : branchService.findOpen()) {
            openBranches.add(branchService.toDto(branch));
        }
        model.addAttribute("branches", openBranches);

        if (branchId == null) {
            if (openBranches.isEmpty()) {
                model.addAttribute("noBranch", true);
                return "customer/menu/list";
            }
            branchId = openBranches.get(0).getBranchId();
        }
        Branch branch = branchService.getById(branchId);

        String selectedTab = normalizeTab(tab);
        List<LocalDate> days = bookableDays();
        LocalDate selectedDay = day;
        if (selectedDay == null) {
            selectedDay = days.get(0);
        }
        if (!days.contains(selectedDay)) {
            model.addAttribute("error", "You can order from today up to "
                    + appSettings.getMaxDaysAhead() + " days ahead. Showing today's menu.");
            selectedDay = days.get(0);
        }

        List<MenuEntryView> entries = new ArrayList<>();
        for (MenuEntryView entry : branchMenuService.buildMenu(branch, selectedDay)) {
            if (selectedTab.equals(TAB_ALL)) {
                entries.add(entry);
            } else if (selectedTab.equals(entry.getGroup())) {
                entries.add(entry);
            }
        }

        model.addAttribute("branch", branchService.toDto(branch));
        model.addAttribute("branchHours", branch.getHoursLabel());
        model.addAttribute("branchOpen", branch.isOpen());
        model.addAttribute("branchClosedForGood", branch.getStatus() == BranchStatus.CLOSED);
        model.addAttribute("entries", entries);
        model.addAttribute("tabs", TABS);
        model.addAttribute("tab", selectedTab);
        model.addAttribute("days", days);
        model.addAttribute("day", selectedDay);
        model.addAttribute("today", days.get(0));

        return "customer/menu/list";
    }

    private String normalizeTab(String tab) {
        if (tab == null) {
            return TAB_ALL;
        }
        String upper = tab.trim().toUpperCase();
        if (TABS.contains(upper)) {
            return upper;
        }
        return TAB_ALL;
    }

    private List<LocalDate> bookableDays() {
        List<LocalDate> days = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= appSettings.getMaxDaysAhead(); i++) {
            days.add(today.plusDays(i));
        }
        return days;
    }
}
