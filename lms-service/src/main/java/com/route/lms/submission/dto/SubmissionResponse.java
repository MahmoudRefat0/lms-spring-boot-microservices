package com.route.lms.submission.dto;

import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record SubmissionResponse(
        Long id,
        Long assignmentId,
        Long studentId,
        String studentName,
        String content,
        Instant submittedAt,
        boolean late,
        BigDecimal score,
        BigDecimal finalScore,
        String feedback,
        String aiFeedbackDraft,
        SubmissionStatus status) {

    // The AI draft is a help for the instructor, so the student gets null there.
    public static SubmissionResponse from(Submission submission, boolean showAiDraft) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getAssignment().getId(),
                submission.getStudent().getId(),
                submission.getStudent().getFullName(),
                submission.getContent(),
                submission.getSubmittedAt(),
                submission.isLate(),
                submission.getScore(),
                submission.getFinalScore(),
                submission.getFeedback(),
                showAiDraft ? submission.getAiFeedbackDraft() : null,
                submission.getStatus());
    }
}
