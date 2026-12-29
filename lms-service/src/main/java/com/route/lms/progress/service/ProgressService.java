package com.route.lms.progress.service;

import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.service.EnrollmentService;
import com.route.lms.progress.dto.LessonProgressResponse;
import com.route.lms.progress.entity.LessonProgress;
import com.route.lms.progress.repository.LessonProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProgressService {

    private final EnrollmentService enrollmentService;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository progressRepository;

    // Idempotent: completing the same lesson again returns the first record.
    @Transactional
    public LessonProgressResponse completeLesson(Long enrollmentId, Long lessonId, Long studentId) {
        Enrollment enrollment = enrollmentService.findOwn(enrollmentId, studentId);
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ENROLLMENT_NOT_ACTIVE", "The enrollment is not active");
        }
        if (enrollment.getCohort().getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_IN_PROGRESS", "The cohort is not in progress");
        }
        Long courseId = enrollment.getCohort().getCourse().getId();
        Lesson lesson = lessonRepository.findByIdAndCourseId(lessonId, courseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LESSON_NOT_FOUND",
                        "The course has no lesson with this id"));

        LessonProgress progress = progressRepository.findByEnrollmentIdAndLessonId(enrollmentId, lessonId)
                .orElseGet(() -> save(enrollment, lesson));
        int percent = ProgressCalculator.percent(
                progressRepository.countByEnrollmentId(enrollmentId), lessonRepository.countByCourseId(courseId));
        return LessonProgressResponse.from(progress, percent);
    }

    private LessonProgress save(Enrollment enrollment, Lesson lesson) {
        LessonProgress progress = new LessonProgress();
        progress.setEnrollment(enrollment);
        progress.setLesson(lesson);
        return progressRepository.save(progress);
    }
}
