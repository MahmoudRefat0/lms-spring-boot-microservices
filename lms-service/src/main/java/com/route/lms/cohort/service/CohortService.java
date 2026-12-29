package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CohortService {

    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;

    @Transactional
    public CohortResponse open(CohortRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATES", "endDate must be after startDate");
        }
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED",
                    "A cohort can be opened only for a published course");
        }
        Cohort cohort = new Cohort();
        cohort.setCourse(course);
        cohort.setName(request.name());
        cohort.setStartDate(request.startDate());
        cohort.setEndDate(request.endDate());
        cohort.setCapacity(request.capacity());
        return CohortResponse.from(cohortRepository.save(cohort));
    }

    @Transactional
    public CohortResponse changeStatus(Long id, CohortStatus next) {
        Cohort cohort = cohortRepository.findWithCourseById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        if (!cohort.getStatus().canChangeTo(next)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_CHANGE",
                    "A cohort cannot change from " + cohort.getStatus() + " to " + next);
        }
        cohort.setStatus(next);
        return CohortResponse.from(cohort);
    }
}
