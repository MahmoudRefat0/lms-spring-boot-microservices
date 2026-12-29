package com.route.lms.submission.repository;

import com.route.lms.submission.entity.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    @EntityGraph(attributePaths = {"student", "assignment.cohort.course"})
    Optional<Submission> findWithDetailsById(Long id);

    // Submissions of withdrawn students are left out.
    @Query("""
            select s from Submission s
            where s.assignment.cohort.id = :cohortId
              and exists (select e from Enrollment e
                          where e.cohort = s.assignment.cohort and e.student = s.student
                            and e.status = com.route.lms.enrollment.entity.EnrollmentStatus.ACTIVE)
            """)
    List<Submission> findOfActiveStudents(@Param("cohortId") Long cohortId);
}
