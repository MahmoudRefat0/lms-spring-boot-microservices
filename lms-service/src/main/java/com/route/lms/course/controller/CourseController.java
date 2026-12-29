package com.route.lms.course.controller;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseResponse;
import com.route.lms.course.dto.CourseSearchRequest;
import com.route.lms.course.dto.CourseSummary;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.service.CourseService;
import com.route.lms.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private static final String INSTRUCTOR_OR_ADMIN = "hasAnyRole('INSTRUCTOR', 'ADMIN')";

    private final CourseService courseService;

    @GetMapping
    public PageResponse<CourseSummary> search(@Valid @ParameterObject CourseSearchRequest request) {
        return courseService.search(request);
    }

    @GetMapping("/{id}")
    public CourseDetailsResponse getDetails(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return courseService.getDetails(id, user);
    }

    @PostMapping
    @PreAuthorize(INSTRUCTOR_OR_ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse create(@Valid @RequestBody CourseRequest request,
                                 @AuthenticationPrincipal UserPrincipal user) {
        return courseService.create(request, user);
    }

    @PutMapping("/{id}")
    @PreAuthorize(INSTRUCTOR_OR_ADMIN)
    public CourseResponse update(@PathVariable Long id,
                                 @Valid @RequestBody CourseRequest request,
                                 @AuthenticationPrincipal UserPrincipal user) {
        return courseService.update(id, request, user);
    }

    @PostMapping("/{id}/lessons")
    @PreAuthorize(INSTRUCTOR_OR_ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse addLesson(@PathVariable Long id,
                                    @Valid @RequestBody LessonRequest request,
                                    @AuthenticationPrincipal UserPrincipal user) {
        return courseService.addLesson(id, request, user);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize(INSTRUCTOR_OR_ADMIN)
    public CourseResponse publish(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return courseService.publish(id, user);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize(INSTRUCTOR_OR_ADMIN)
    public CourseResponse archive(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return courseService.archive(id, user);
    }
}
