package com.route.lms.submission.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.policy.LatePolicyStrategy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.service.CourseAccess;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.UserPrincipal;
import com.route.lms.submission.dto.GradeRequest;
import com.route.lms.submission.dto.SubmissionRequest;
import com.route.lms.submission.dto.SubmissionResponse;
import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import com.route.lms.submission.repository.SubmissionRepository;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final LatePolicyFactory latePolicyFactory;

    @Transactional
    public SubmissionResponse submit(Long assignmentId, SubmissionRequest request, Long studentId) {
        Assignment assignment = assignmentRepository.findWithCohortById(assignmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ASSIGNMENT_NOT_FOUND",
                        "Assignment not found"));
        if (!enrollmentRepository.existsByStudentIdAndCohortIdAndStatus(
                studentId, assignment.getCohort().getId(), EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                    "You need an active enrollment in this cohort");
        }
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, studentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_SUBMITTED", "You already submitted this assignment");
        }
        boolean late = Instant.now().isAfter(assignment.getDueAt());
        if (late) {
            strategyOf(assignment).checkLateSubmission(assignment);
        }

        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(userRepository.getReferenceById(studentId));
        submission.setContent(request.content());
        submission.setLate(late);
        return SubmissionResponse.from(submissionRepository.save(submission), false);
    }

    @Transactional
    public SubmissionResponse grade(Long id, GradeRequest request, UserPrincipal user) {
        Submission submission = findVisible(id, user);
        Assignment assignment = submission.getAssignment();
        CourseAccess.requireInstructor(assignment.getCohort().getCourse(), user);
        if (assignment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_COMPLETED",
                    "The final grades of this cohort are already calculated");
        }
        BigDecimal score = request.score();
        if (score.compareTo(BigDecimal.valueOf(assignment.getMaxScore())) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SCORE_TOO_HIGH",
                    "The score must be between 0 and " + assignment.getMaxScore());
        }
        submission.setScore(score);
        submission.setFinalScore(submission.isLate()
                ? strategyOf(assignment).finalScore(score, assignment)
                : score);
        submission.setFeedback(request.feedback());
        submission.setStatus(SubmissionStatus.GRADED);
        return SubmissionResponse.from(submission, true);
    }

    @Transactional(readOnly = true)
    public SubmissionResponse get(Long id, UserPrincipal user) {
        Submission submission = findVisible(id, user);
        return SubmissionResponse.from(submission, !isAuthor(submission, user));
    }

    // Anyone who may not see the submission gets 404, the same answer as for an id that does not exist.
    private Submission findVisible(Long id, UserPrincipal user) {
        return submissionRepository.findWithDetailsById(id)
                .filter(submission -> canSee(submission, user))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBMISSION_NOT_FOUND",
                        "Submission not found"));
    }

    private boolean canSee(Submission submission, UserPrincipal user) {
        Course course = submission.getAssignment().getCohort().getCourse();
        return user.isAdmin() || isAuthor(submission, user) || CourseAccess.isInstructor(course, user);
    }

    private boolean isAuthor(Submission submission, UserPrincipal user) {
        return submission.getStudent().getId().equals(user.getId());
    }

    private LatePolicyStrategy strategyOf(Assignment assignment) {
        return latePolicyFactory.get(assignment.getLatePolicy());
    }
}
