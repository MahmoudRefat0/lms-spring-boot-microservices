package com.route.lms.certificate.dto;

import com.route.lms.certificate.entity.Certificate;
import com.route.lms.enrollment.entity.Enrollment;

import java.math.BigDecimal;
import java.time.Instant;

// Public, so it holds no email, phone or ids.
public record CertificateResponse(String studentName, String courseTitle, BigDecimal finalGrade, Instant issuedAt) {

    public static CertificateResponse from(Certificate certificate) {
        Enrollment enrollment = certificate.getEnrollment();
        return new CertificateResponse(enrollment.getStudent().getFullName(),
                enrollment.getCohort().getCourse().getTitle(),
                certificate.getFinalGrade(), certificate.getIssuedAt());
    }
}
