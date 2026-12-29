package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.progress.service.ProgressCalculator;

public record MyEnrollmentResponse(Long id, String courseTitle, String cohortName, EnrollmentStatus status,
                                   int progressPercent) {

    public static MyEnrollmentResponse from(MyEnrollmentRow row) {
        return new MyEnrollmentResponse(row.id(), row.courseTitle(), row.cohortName(), row.status(),
                ProgressCalculator.percent(row.completedLessons(), row.totalLessons()));
    }
}
