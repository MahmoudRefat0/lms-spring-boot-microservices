package com.route.lms.report.controller;

import com.route.lms.report.dto.CohortReportRow;
import com.route.lms.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    // Without minEnrollments, every cohort is returned.
    @GetMapping("/cohorts")
    public List<CohortReportRow> cohorts(@RequestParam(defaultValue = "0") int minEnrollments) {
        return reportService.cohorts(minEnrollments);
    }
}
