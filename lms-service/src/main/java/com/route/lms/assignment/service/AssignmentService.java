package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.service.CourseAccess;
import com.route.lms.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final CohortRepository cohortRepository;

    @Transactional
    public AssignmentResponse create(Long cohortId, AssignmentRequest request, UserPrincipal user) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        CourseAccess.requireInstructor(cohort.getCourse(), user);
        if (cohort.getStatus() == CohortStatus.COMPLETED || cohort.getStatus() == CohortStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_ENDED", "The cohort is completed or cancelled");
        }
        boolean hasPenalty = request.latePolicy() == LatePolicy.FIXED_PENALTY;
        if (hasPenalty && request.penaltyPercent() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PENALTY_REQUIRED",
                    "penaltyPercent is required when latePolicy is FIXED_PENALTY");
        }

        Assignment assignment = new Assignment();
        assignment.setCohort(cohort);
        assignment.setTitle(request.title());
        assignment.setDescription(request.description());
        assignment.setMaxScore(request.maxScore());
        assignment.setDueAt(request.dueAt());
        assignment.setLatePolicy(request.latePolicy());
        assignment.setPenaltyPercent(hasPenalty ? request.penaltyPercent() : null);
        return AssignmentResponse.from(assignmentRepository.save(assignment));
    }
}
