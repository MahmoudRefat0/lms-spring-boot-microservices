package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.dto.MyEnrollmentRow;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCohortId(Long studentId, Long cohortId);

    boolean existsByStudentIdAndCohortIdAndStatus(Long studentId, Long cohortId, EnrollmentStatus status);

    boolean existsByStudentIdAndCohortIdAndStatusNot(Long studentId, Long cohortId, EnrollmentStatus status);

    boolean existsByStudentIdAndCohortCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    boolean existsByStudentIdAndCohortCourseIdAndStatusNot(Long studentId, Long courseId, EnrollmentStatus status);

    // Uses the index on (cohort_id, status).
    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @EntityGraph(attributePaths = "student")
    Page<Enrollment> findByCohortId(Long cohortId, Pageable pageable);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCohortIdAndFinalGradeIsNotNull(Long cohortId);

    // Counts the lessons in the same query, so the list does not need extra queries per enrollment.
    @Query("""
            select new com.route.lms.enrollment.dto.MyEnrollmentRow(
                e.id, course.title, cohort.name, e.status,
                (select count(p) from LessonProgress p where p.enrollment = e),
                (select count(l) from Lesson l where l.course = course))
            from Enrollment e
            join e.cohort cohort
            join cohort.course course
            where e.student.id = :studentId
            order by e.enrolledAt desc, e.id desc
            """)
    List<MyEnrollmentRow> findMine(@Param("studentId") Long studentId);
}
