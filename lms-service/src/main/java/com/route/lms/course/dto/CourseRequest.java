package com.route.lms.course.dto;

import com.route.lms.course.entity.CourseLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

// Used to create and to update a course. The status and the instructor cannot be sent.
public record CourseRequest(

        @NotBlank
        @Size(min = 3, max = 150)
        String title,

        @NotBlank
        String description,

        @NotNull
        CourseLevel level,

        Long prerequisiteId,

        // Tag names, for example ["java", "spring"].
        Set<@NotBlank @Size(max = 50) String> tags) {

    public CourseRequest {
        tags = tags == null ? Set.of() : tags;
    }
}
