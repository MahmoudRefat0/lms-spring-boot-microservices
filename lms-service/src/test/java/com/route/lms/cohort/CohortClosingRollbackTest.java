package com.route.lms.cohort;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.certificate.service.VerificationCodeGenerator;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.cohort.service.CohortClosingService;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import com.route.lms.submission.repository.SubmissionRepository;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Closing is all or nothing. Not @Transactional, because the real rollback is what is tested here.
 * The rows created here are deleted after the test.
 */
@SpringBootTest
class CohortClosingRollbackTest {

    @Autowired
    private CohortClosingService closingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CohortRepository cohortRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private CertificateRepository certificateRepository;

    @MockitoSpyBean
    private VerificationCodeGenerator codeGenerator;

    private Cohort cohort;
    private Assignment assignment;
    private final List<Enrollment> enrollments = new ArrayList<>();
    private final List<Submission> submissions = new ArrayList<>();

    @BeforeEach
    void createCohortWithTwoPassingStudents() {
        Course course = courseRepository.findAll().get(0);
        cohort = new Cohort();
        cohort.setCourse(course);
        cohort.setName("Rollback test cohort");
        cohort.setStartDate(LocalDate.of(2027, 2, 1));
        cohort.setEndDate(LocalDate.of(2027, 3, 1));
        cohort.setCapacity(5);
        cohort.setStatus(CohortStatus.IN_PROGRESS);
        cohortRepository.save(cohort);

        assignment = new Assignment();
        assignment.setCohort(cohort);
        assignment.setTitle("Homework");
        assignment.setDescription("Used by CohortClosingRollbackTest");
        assignment.setMaxScore(100);
        assignment.setDueAt(Instant.parse("2099-01-01T00:00:00Z"));
        assignment.setLatePolicy(LatePolicy.REJECT_LATE);
        assignmentRepository.save(assignment);

        addPassingStudent("ahmed@route.dev");
        addPassingStudent("sara@route.dev");
    }

    @AfterEach
    void deleteRows() {
        submissionRepository.deleteAll(submissions);
        enrollmentRepository.deleteAllById(enrollments.stream().map(Enrollment::getId).toList());
        assignmentRepository.delete(assignment);
        cohortRepository.deleteById(cohort.getId());
    }

    @Test
    void failureOnTheSecondStudentUndoesTheFirstOne() {
        long certificatesBefore = certificateRepository.count();
        doCallRealMethod().doThrow(new IllegalStateException("Simulated failure")).when(codeGenerator).generate();

        assertThatThrownBy(() -> closingService.close(cohort.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Simulated failure");

        // Both students were reached, so the first certificate was really inserted before the failure.
        verify(codeGenerator, times(2)).generate();
        assertThat(certificateRepository.count()).isEqualTo(certificatesBefore);
        assertThat(cohortRepository.findById(cohort.getId()).orElseThrow().getStatus())
                .isEqualTo(CohortStatus.IN_PROGRESS);
        for (Enrollment enrollment : enrollments) {
            Enrollment stored = enrollmentRepository.findById(enrollment.getId()).orElseThrow();
            assertThat(stored.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            assertThat(stored.getFinalGrade()).isNull();
        }
    }

    private void addPassingStudent(String email) {
        User student = userRepository.findByEmail(email).orElseThrow();
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCohort(cohort);
        enrollments.add(enrollmentRepository.save(enrollment));

        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent("Answer");
        submission.setScore(new BigDecimal("90"));
        submission.setFinalScore(new BigDecimal("90"));
        submission.setFeedback("Good");
        submission.setStatus(SubmissionStatus.GRADED);
        submissions.add(submissionRepository.save(submission));
    }
}
