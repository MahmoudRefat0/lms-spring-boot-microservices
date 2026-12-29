package com.route.lms.course.service;

import com.route.lms.course.entity.Course;
import com.route.lms.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;

/**
 * Ownership check. @PreAuthorize checks the role, this checks that the course belongs to the user.
 */
public final class CourseAccess {

    private CourseAccess() {
    }

    public static boolean isInstructor(Course course, UserPrincipal user) {
        return course.getInstructor().getId().equals(user.getId());
    }

    public static void requireInstructor(Course course, UserPrincipal user) {
        if (!isInstructor(course, user)) {
            throw new AccessDeniedException("Not the instructor of this course");
        }
    }

    public static void requireInstructorOrAdmin(Course course, UserPrincipal user) {
        if (!user.isAdmin()) {
            requireInstructor(course, user);
        }
    }
}
