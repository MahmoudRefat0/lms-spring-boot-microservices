package com.route.lms.course.dto;

import com.route.lms.course.entity.CourseLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

// Query parameters of the course list. All of them are optional.
public record CourseSearchRequest(

        String q,

        CourseLevel level,

        String tag,

        @Min(0)
        Integer page,

        @Min(1)
        @Max(50)
        Integer size,

        @Pattern(regexp = "title|newest", message = "must be title or newest")
        String sort) {

    public CourseSearchRequest {
        page = page == null ? 0 : page;
        size = size == null ? 10 : size;
        sort = sort == null ? "newest" : sort;
    }
}
