package com.route.lms.course;

import com.route.lms.config.CacheConfig;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.service.CourseService;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.repository.UserRepository;
import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses the real Oracle and Redis. Not @Transactional, because the cache changes only after a real commit.
 * The course created here is deleted after each test.
 */
@Slf4j
@SpringBootTest
class CourseCacheTest {

    @Autowired
    private CourseService courseService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private UserPrincipal instructor;
    private Long courseId;

    @BeforeEach
    void createCourse() {
        instructor = UserPrincipal.from(userRepository.findByEmail("mona@route.dev").orElseThrow());
        courseId = courseService.create(request("Cache Test Course"), instructor).id();
    }

    @AfterEach
    void deleteCourse() {
        courseRepository.deleteById(courseId);
        cacheManager.getCache(CacheConfig.COURSES).evict(courseId);
    }

    @Test
    void secondReadRunsNoSql() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);

        statistics.clear();
        log.info("Course details, first call started");
        CourseDetailsResponse first = courseService.getDetails(courseId, instructor);
        log.info("Course details, first call finished");
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);

        statistics.clear();
        log.info("Course details, second call started");
        CourseDetailsResponse second = courseService.getDetails(courseId, instructor);
        log.info("Course details, second call finished");
        assertThat(statistics.getPrepareStatementCount()).isZero();
        assertThat(second).isEqualTo(first);
    }

    @Test
    void everyChangeRemovesTheCachedCourse() {
        assertThat(details().lessons()).isEmpty();

        courseService.addLesson(courseId, new LessonRequest("Lesson 1", "Content", 1, 10), instructor);
        assertThat(details().lessons()).hasSize(1);

        courseService.publish(courseId, instructor);
        assertThat(details().status()).isEqualTo(CourseStatus.PUBLISHED);

        courseService.update(courseId, request("Cache Test Course Updated"), instructor);
        assertThat(details().title()).isEqualTo("Cache Test Course Updated");

        courseService.archive(courseId, instructor);
        assertThat(details().status()).isEqualTo(CourseStatus.ARCHIVED);
    }

    private CourseDetailsResponse details() {
        return courseService.getDetails(courseId, instructor);
    }

    private CourseRequest request(String title) {
        return new CourseRequest(title, "Used by CourseCacheTest", CourseLevel.BEGINNER, null, Set.of("java"));
    }
}
