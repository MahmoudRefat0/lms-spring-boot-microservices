package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.LeaderboardEntry;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.service.CourseAccess;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private static final int TOP = 10;

    // Highest grade first. Students with the same grade are ordered by name.
    private static final Comparator<LeaderboardEntry> BEST_FIRST =
            Comparator.comparing(LeaderboardEntry::finalGrade).reversed()
                    .thenComparing(LeaderboardEntry::studentName);

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;

    // Empty until the cohort is closed, because the final grades are calculated then.
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> top(Long cohortId, UserPrincipal user) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        boolean isStudent = enrollmentRepository.existsByStudentIdAndCohortIdAndStatusNot(
                user.getId(), cohortId, EnrollmentStatus.WITHDRAWN);
        if (!isStudent && !CourseAccess.isInstructor(cohort.getCourse(), user)) {
            throw new AccessDeniedException("Not a student or the instructor of this cohort");
        }
        return enrollmentRepository.findByCohortIdAndFinalGradeIsNotNull(cohortId).stream()
                .map(enrollment -> new LeaderboardEntry(
                        enrollment.getStudent().getFullName(), enrollment.getFinalGrade()))
                .sorted(BEST_FIRST)
                .limit(TOP)
                .toList();
    }
}
