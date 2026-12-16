package com.morningleaf.mvc.service.report;

import com.morningleaf.mvc.dto.report.response.AdminDashboardView;
import com.morningleaf.mvc.dto.report.response.ManagerDashboardView;
import com.morningleaf.mvc.entity.branch.Branch;
import java.time.LocalDate;

/** Chain-wide Admin dashboard (V12, F-AD07) and branch-scoped Manager dashboard (F7, F-BM06). */
public interface DashboardService {

    AdminDashboardView buildAdminDashboard(LocalDate day);

    ManagerDashboardView buildManagerDashboard(Branch branch, LocalDate day);
}
