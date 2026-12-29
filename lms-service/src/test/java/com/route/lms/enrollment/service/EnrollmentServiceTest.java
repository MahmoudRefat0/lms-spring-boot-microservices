package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * One test for each enrollment rule, plus the success case.
 * The rule tests also check that the later rules were not reached, which proves the order.
 */
@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    private static final Long COHORT_ID = 10L;
    private static final Long STUDENT_ID = 20L;
    private static final Long PREREQUISITE_ID = 30L;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CohortRepository cohortRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private EnrollmentService enrollmentService;

    private Cohort cohort;

    @BeforeEach
    void setUp() {
        Course prerequisite = new Course();
        prerequisite.setId(PREREQUISITE_ID);
        Course course = new Course();
        course.setPrerequisite(prerequisite);

        cohort = new Cohort();
        cohort.setId(COHORT_ID);
        cohort.setName("Spring Boot - Feb 2027");
        cohort.setCourse(course);
        cohort.setCapacity(2);
        when(cohortRepository.findWithCourseById(COHORT_ID)).thenReturn(Optional.of(cohort));
    }

    @Test
    void rule1_cohortMustBeOpen() {
        cohort.setStatus(CohortStatus.IN_PROGRESS);

        assertRejected(HttpStatus.CONFLICT, "COHORT_NOT_OPEN");
        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void rule2_studentMustNotBeEnrolledAlready() {
        alreadyEnrolled(true);

        assertRejected(HttpStatus.CONFLICT, "ALREADY_ENROLLED");
        verify(enrollmentRepository, never()).existsByStudentIdAndCohortCourseIdAndStatus(any(), any(), any());
    }

    @Test
    void rule3_prerequisiteMustBePassed() {
        alreadyEnrolled(false);
        prerequisitePassed(false);

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY, "PREREQUISITE_NOT_MET");
        verify(enrollmentRepository, never()).countByCohortIdAndStatus(any(), any());
    }

    @Test
    void rule4_cohortMustHaveFreeSeat() {
        alreadyEnrolled(false);
        prerequisitePassed(true);
        activeSeats(2);

        assertRejected(HttpStatus.CONFLICT, "COHORT_FULL");
    }

    @Test
    void enrollsStudentAndPublishesEvent() {
        alreadyEnrolled(false);
        prerequisitePassed(true);
        activeSeats(1);
        User student = new User();
        student.setId(STUDENT_ID);
        student.setFullName("Ahmed Ali");
        when(userRepository.getReferenceById(STUDENT_ID)).thenReturn(student);
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(call -> {
            Enrollment enrollment = call.getArgument(0);
            enrollment.setId(99L);
            return enrollment;
        });

        EnrollmentResponse response = enrollmentService.enroll(COHORT_ID, STUDENT_ID);

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ACTIVE);
        verify(eventPublisher).publishEvent(new EnrollmentConfirmed(99L, "Ahmed Ali", "Spring Boot - Feb 2027"));
    }

    private void alreadyEnrolled(boolean value) {
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(value);
    }

    private void prerequisitePassed(boolean value) {
        when(enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                STUDENT_ID, PREREQUISITE_ID, EnrollmentStatus.PASSED)).thenReturn(value);
    }

    private void activeSeats(long count) {
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(count);
    }

    private void assertRejected(HttpStatus status, String code) {
        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, STUDENT_ID))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(status);
                    assertThat(ex.getCode()).isEqualTo(code);
                });
        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }
}
