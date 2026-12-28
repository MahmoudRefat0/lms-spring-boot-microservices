package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/**
 * Small WHERE conditions. The service joins only the ones the client asked for.
 */
public final class CourseSpecifications {

    private static final char ESCAPE = '\\';

    private CourseSpecifications() {
    }

    public static Specification<Course> isPublished() {
        return (course, query, cb) -> cb.equal(course.get("status"), CourseStatus.PUBLISHED);
    }

    public static Specification<Course> titleContains(String text) {
        // % and _ are wildcards in LIKE, so they are escaped to be searched as normal characters.
        String pattern = "%" + text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return (course, query, cb) -> cb.like(cb.lower(course.get("title")), pattern, ESCAPE);
    }

    public static Specification<Course> hasLevel(CourseLevel level) {
        return (course, query, cb) -> cb.equal(course.get("level"), level);
    }

    public static Specification<Course> hasTag(String tag) {
        return (course, query, cb) -> cb.equal(course.join("tags").get("name"), tag.toLowerCase(Locale.ROOT));
    }
}
