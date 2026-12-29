package com.route.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record FeedbackDraft(
        @NotBlank String assignmentDescription,
        @NotNull @Positive Integer maxScore,
        @NotBlank String submission) implements AssistRequest {
}
