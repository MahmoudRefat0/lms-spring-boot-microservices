package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;

// One row of the query behind "my enrollments".
public record MyEnrollmentRow(Long id, String courseTitle, String cohortName, EnrollmentStatus status,
                              Long completedLessons, Long totalLessons) {
}
