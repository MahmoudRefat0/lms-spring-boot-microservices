package com.route.lms.progress.dto;

import com.route.lms.progress.entity.LessonProgress;

import java.time.Instant;

public record LessonProgressResponse(Long id, Long lessonId, Instant completedAt, int progressPercent) {

    public static LessonProgressResponse from(LessonProgress progress, int progressPercent) {
        return new LessonProgressResponse(progress.getId(), progress.getLesson().getId(),
                progress.getCompletedAt(), progressPercent);
    }
}
