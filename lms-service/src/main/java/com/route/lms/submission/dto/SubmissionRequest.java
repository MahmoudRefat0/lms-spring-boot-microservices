package com.route.lms.submission.dto;

import jakarta.validation.constraints.NotBlank;

// The answer text or a GitHub link.
public record SubmissionRequest(@NotBlank String content) {
}
