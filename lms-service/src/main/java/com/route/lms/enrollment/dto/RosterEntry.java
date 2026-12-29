package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record RosterEntry(Long enrollmentId, Long studentId, String fullName, String email,
                          EnrollmentStatus status, Instant enrolledAt, BigDecimal finalGrade) {

    public static RosterEntry from(Enrollment enrollment) {
        return new RosterEntry(enrollment.getId(), enrollment.getStudent().getId(),
                enrollment.getStudent().getFullName(), enrollment.getStudent().getEmail(),
                enrollment.getStatus(), enrollment.getEnrolledAt(), enrollment.getFinalGrade());
    }
}
