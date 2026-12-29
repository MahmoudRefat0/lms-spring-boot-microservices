package com.route.lms.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LessonQuestionRequest(@NotBlank @Size(max = 1000) String question) {
}
