package com.route.lms.cohort.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.certificate.service.CertificateService;
import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.grading.service.GradeCalculator;
import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import com.route.lms.submission.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CohortClosingService {

    private static final BigDecimal PASSING_GRADE = BigDecimal.valueOf(60);

    private final CohortRepository cohortRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CertificateService certificateService;

    // One transaction: if anything fails, no grade, certificate or status is saved.
    @Transactional
    public CloseCohortResponse close(Long cohortId) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_IN_PROGRESS",
                    "Only a cohort in progress can be closed");
        }
        List<Integer> maxScores = assignmentRepository.findByCohortId(cohortId).stream()
                .map(Assignment::getMaxScore)
                .toList();
        if (maxScores.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "NO_ASSIGNMENTS",
                    "The cohort has no assignments, so there is nothing to grade");
        }
        List<Enrollment> enrollments =
                enrollmentRepository.findByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        List<Submission> submissions = submissionRepository.findOfActiveStudents(cohortId);
        requireAllGraded(submissions);

        int passed = 0;
        for (Enrollment enrollment : enrollments) {
            if (applyFinalGrade(enrollment, submissions, maxScores)) {
                certificateService.issue(enrollment);
                passed++;
            }
        }
        cohort.setStatus(CohortStatus.COMPLETED);
        return new CloseCohortResponse(cohortId, cohort.getStatus(), passed, enrollments.size() - passed);
    }

    // Returns true when the student passed.
    private boolean applyFinalGrade(Enrollment enrollment, List<Submission> submissions, List<Integer> maxScores) {
        Long studentId = enrollment.getStudent().getId();
        List<BigDecimal> finalScores = submissions.stream()
                .filter(submission -> submission.getStudent().getId().equals(studentId))
                .map(Submission::getFinalScore)
                .toList();
        BigDecimal grade = GradeCalculator.finalGrade(finalScores, maxScores);
        boolean passed = grade.compareTo(PASSING_GRADE) >= 0;
        enrollment.setFinalGrade(grade);
        enrollment.setStatus(passed ? EnrollmentStatus.PASSED : EnrollmentStatus.FAILED);
        return passed;
    }

    // A student must not fail because the instructor has not graded the work yet.
    private void requireAllGraded(List<Submission> submissions) {
        long ungraded = submissions.stream()
                .filter(submission -> submission.getStatus() == SubmissionStatus.SUBMITTED)
                .count();
        if (ungraded > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "UNGRADED_SUBMISSIONS",
                    "Submissions that still need a grade: " + ungraded);
        }
    }
}
