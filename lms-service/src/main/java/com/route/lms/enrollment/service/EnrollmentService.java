package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.dto.PageQuery;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.service.CourseAccess;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntry;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    // The rules run in this order, and the first one that fails stops the enrollment.
    @Transactional
    public EnrollmentResponse enroll(Long cohortId, Long studentId) {
        Cohort cohort = findCohort(cohortId);
        requireOpen(cohort);
        requireNotEnrolled(cohort, studentId);
        requirePrerequisitePassed(cohort.getCourse(), studentId);
        requireFreeSeat(cohort);

        User student = userRepository.getReferenceById(studentId);
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCohort(cohort);
        Enrollment saved = enrollmentRepository.save(enrollment);

        eventPublisher.publishEvent(
                new EnrollmentConfirmed(saved.getId(), student.getFullName(), cohort.getName()));
        return EnrollmentResponse.from(saved);
    }

    // The row stays with status WITHDRAWN. Only ACTIVE rows take a seat, so the seat is free again.
    @Transactional
    public void withdraw(Long enrollmentId, Long studentId) {
        Enrollment enrollment = findOwn(enrollmentId, studentId);
        if (enrollment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_COMPLETED", "The cohort is already completed");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ENROLLMENT_NOT_ACTIVE", "The enrollment is not active");
        }
        enrollment.setStatus(EnrollmentStatus.WITHDRAWN);
    }

    @Transactional(readOnly = true)
    public List<MyEnrollmentResponse> findMine(Long studentId) {
        return enrollmentRepository.findMine(studentId).stream().map(MyEnrollmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<RosterEntry> roster(Long cohortId, PageQuery query, UserPrincipal user) {
        CourseAccess.requireInstructorOrAdmin(findCohort(cohortId).getCourse(), user);
        PageRequest page = PageRequest.of(query.page(), query.size(), Sort.by("student.fullName", "id"));
        return PageResponse.from(enrollmentRepository.findByCohortId(cohortId, page), RosterEntry::from);
    }

    // For other services: call it inside their transaction. It returns the entity, so never return it from a controller.
    @Transactional(readOnly = true)
    public Enrollment findOwn(Long enrollmentId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ENROLLMENT_NOT_FOUND",
                        "Enrollment not found"));
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw new AccessDeniedException("Not the student of this enrollment");
        }
        return enrollment;
    }

    private void requireOpen(Cohort cohort) {
        if (cohort.getStatus() != CohortStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_OPEN", "The cohort is not open for enrollment");
        }
    }

    private void requireNotEnrolled(Cohort cohort, Long studentId) {
        if (enrollmentRepository.existsByStudentIdAndCohortId(studentId, cohort.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ENROLLED", "You already enrolled in this cohort");
        }
    }

    private void requirePrerequisitePassed(Course course, Long studentId) {
        Course prerequisite = course.getPrerequisite();
        if (prerequisite != null && !enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                studentId, prerequisite.getId(), EnrollmentStatus.PASSED)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PREREQUISITE_NOT_MET",
                    "You must pass the prerequisite course first");
        }
    }

    private void requireFreeSeat(Cohort cohort) {
        long activeSeats = enrollmentRepository.countByCohortIdAndStatus(cohort.getId(), EnrollmentStatus.ACTIVE);
        if (activeSeats >= cohort.getCapacity()) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_FULL", "The cohort has no free seats");
        }
    }

    private Cohort findCohort(Long id) {
        return cohortRepository.findWithCourseById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
    }
}
