package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);

    // Loads the course with its instructor, tags and lessons in one query.
    // Without the entity graph, each of them needs one more query.
    @EntityGraph(attributePaths = {"instructor", "tags", "lessons"})
    Optional<Course> findWithDetailsById(Long id);

    // Loads the instructors in the same query, because the list shows their names.
    @Override
    @EntityGraph(attributePaths = "instructor")
    Page<Course> findAll(Specification<Course> specification, Pageable pageable);
}
