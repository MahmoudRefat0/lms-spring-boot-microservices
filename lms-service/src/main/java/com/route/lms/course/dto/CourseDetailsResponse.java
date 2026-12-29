package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Tag;

import java.util.List;

public record CourseDetailsResponse(
        Long id,
        String title,
        String description,
        CourseLevel level,
        CourseStatus status,
        Long instructorId,
        String instructorName,
        Long prerequisiteId,
        List<String> tags,
        List<LessonResponse> lessons) {

    // The lessons are already ordered by orderIndex, because of @OrderBy in the Course entity.
    public static CourseDetailsResponse from(Course course) {
        return new CourseDetailsResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getLevel(),
                course.getStatus(),
                course.getInstructor().getId(),
                course.getInstructor().getFullName(),
                course.getPrerequisite() == null ? null : course.getPrerequisite().getId(),
                course.getTags().stream().map(Tag::getName).sorted().toList(),
                course.getLessons().stream().map(LessonResponse::from).toList());
    }
}
