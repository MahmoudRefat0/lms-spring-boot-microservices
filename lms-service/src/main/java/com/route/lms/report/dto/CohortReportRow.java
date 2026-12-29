package com.route.lms.report.dto;

import java.math.BigDecimal;

// averageFinalGrade is null until the cohort is closed.
public record CohortReportRow(String courseTitle, String cohortName, int enrolledCount, int passedCount,
                              BigDecimal averageFinalGrade) {
}
