package com.morningleaf.mvc.service.report;

import com.morningleaf.mvc.dto.report.AdminDashboardView;
import java.time.LocalDate;

/** Chain-wide snapshot for the Admin dashboard (V12, F-AD07). */
public interface DashboardService {

    AdminDashboardView buildAdminDashboard(LocalDate day);
}
