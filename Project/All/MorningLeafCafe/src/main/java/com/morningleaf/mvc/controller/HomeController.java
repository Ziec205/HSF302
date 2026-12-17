package com.morningleaf.mvc.controller;

import com.morningleaf.mvc.dto.branch.response.BranchCardDTO;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Renders the Morning Leaf Cafe customer homepage. */
@Controller
public class HomeController {
    private final BranchService branchService;
    private final BranchMenuService branchMenuService;

    public HomeController(BranchService branchService, BranchMenuService branchMenuService) {
        this.branchService = branchService;
        this.branchMenuService = branchMenuService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<BranchCardDTO> branches = new ArrayList<>();
        List<Branch> openBranches = new  ArrayList<>();
        for (Branch branch : branchService.findAll()) {
            if (branch.getStatus() == BranchStatus.CLOSED) {
                continue;
            }

            branches.add(BranchCardDTO.toDto(branch));
            if (branch.isOpen()) {
                openBranches.add(branch);
            }
        }
        model.addAttribute("branches", branches);
        model.addAttribute("openCount", openBranches.size());

        List<MenuEntryView> featured = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Branch branch : openBranches) {
            featured = pickFeatured(branchMenuService.buildMenu(branch, today));
            if (!featured.isEmpty()) {
                model.addAttribute("featuredBranch", BranchCardDTO.toDto(branch));
                break;
            }
        }
        model.addAttribute("featured", featured);
        return "home";
    }

    private List<MenuEntryView> pickFeatured(List<MenuEntryView> menu) {
        List<MenuEntryView> featured = new ArrayList<>();
        Set<String> groupsTaken = new HashSet<>();
        for (MenuEntryView entry : menu) {
            if (!entry.isAvailable()) {
                continue;
            }
            if (groupsTaken.contains(entry.getGroup())) {
                continue;
            }
            groupsTaken.add(entry.getGroup());
            featured.add(entry);
        }
        return featured;
    }
}
