package com.route.assistant.dto;

import jakarta.validation.constraints.NotBlank;

public record LessonQuestion(
        @NotBlank String lessonTitle,
        @NotBlank String lessonContent,
        @NotBlank String question) implements AssistRequest {
}
