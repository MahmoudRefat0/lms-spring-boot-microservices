package com.route.lms.course.service;

import com.route.lms.common.error.ApiException;
import com.route.lms.config.CacheConfig;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads course details through the cache.
 * It is a separate class because @Cacheable is ignored when a class calls its own method.
 */
@Component
@RequiredArgsConstructor
public class CourseDetailsReader {

    private final CourseRepository courseRepository;

    @Cacheable(cacheNames = CacheConfig.COURSES, key = "#id")
    @Transactional(readOnly = true)
    public CourseDetailsResponse read(Long id) {
        return courseRepository.findWithDetailsById(id)
                .map(CourseDetailsResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));
    }
}
