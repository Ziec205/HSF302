package com.morningleaf.mvc.service.report;

import com.morningleaf.mvc.entity.branch.Branch;
import java.time.LocalDate;
import java.util.Map;

/** Revenue and order reports (F-AD07, F-BM06). */
public interface ReportService {

    Map<String, Object> build(Branch branchOrNull, LocalDate from, LocalDate to);
}
