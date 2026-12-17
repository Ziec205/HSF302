package com.morningleaf.mvc.service.report;

import com.morningleaf.mvc.dto.report.response.AdminDashboardView;
import com.morningleaf.mvc.dto.report.response.ManagerDashboardView;
import com.morningleaf.mvc.entity.branch.Branch;
import java.time.LocalDate;

public interface DashboardService {

    AdminDashboardView buildAdminDashboard(LocalDate day);

    ManagerDashboardView buildManagerDashboard(Branch branch, LocalDate day);
}
