package com.route.lms.submission.repository;

import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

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

    List<Submission> findByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    // Updates one column only, and only while the submission is ungraded.
    // Saving the whole entity could overwrite a grade that was entered while the AI was working.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Submission s set s.aiFeedbackDraft = :draft
            where s.id = :id and s.status = com.route.lms.submission.entity.SubmissionStatus.SUBMITTED
            """)
    int saveAiDraft(@Param("id") Long id, @Param("draft") String draft);
}
