package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;

// One row of the course list.
public record CourseSummary(Long id, String title, CourseLevel level, String instructorName) {

    public static CourseSummary from(Course course) {
        return new CourseSummary(course.getId(), course.getTitle(), course.getLevel(),
                course.getInstructor().getFullName());
    }
}
