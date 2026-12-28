package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Tag;

import java.util.List;

public record CourseResponse(
        Long id,
        String title,
        String description,
        CourseLevel level,
        CourseStatus status,
        String instructorName,
        Long prerequisiteId,
        List<String> tags) {

    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getLevel(),
                course.getStatus(),
                course.getInstructor().getFullName(),
                course.getPrerequisite() == null ? null : course.getPrerequisite().getId(),
                course.getTags().stream().map(Tag::getName).sorted().toList());
    }
}
