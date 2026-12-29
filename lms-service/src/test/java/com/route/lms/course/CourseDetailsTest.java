package com.route.lms.course;

import com.route.lms.config.CacheConfig;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs against the real database with the courses of DevDataSeeder.
 */
@Slf4j
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseDetailsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void loadsCourseWithTagsAndLessonsInOneQuery() throws Exception {
        Long id = idOf("Spring Boot Essentials");
        UserPrincipal student = userOf("ahmed@route.dev");
        // Forget everything loaded so far, so that the request really goes to the database.
        entityManager.clear();
        cacheManager.getCache(CacheConfig.COURSES).evictIfPresent(id);
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        log.info("GET /api/v1/courses/{} started", id);
        getCourse(id, student)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorName").value("Mona Adel"))
                .andExpect(jsonPath("$.tags", contains("database", "java", "spring")))
                .andExpect(jsonPath("$.lessons[*].orderIndex", contains(1, 2, 3)));
        log.info("GET /api/v1/courses/{} finished", id);

        assertThat(statistics.getPrepareStatementCount()).as("number of SQL queries").isEqualTo(1);
    }

    @Test
    void draftIsVisibleOnlyToItsInstructorAndAdmins() throws Exception {
        Long id = idOf("Docker for Developers");

        getCourse(id, userOf("karim@route.dev")).andExpect(status().isOk());
        getCourse(id, userOf("admin@route.dev")).andExpect(status().isOk());
        getCourse(id, userOf("mona@route.dev")).andExpect(status().isNotFound());
        getCourse(id, userOf("ahmed@route.dev"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"));
    }

    private ResultActions getCourse(Long id, UserPrincipal principal) throws Exception {
        return mockMvc.perform(get("/api/v1/courses/{id}", id).with(user(principal)));
    }

    private Long idOf(String title) {
        return courseRepository.findAll().stream()
                .filter(course -> course.getTitle().equals(title))
                .map(Course::getId)
                .findFirst()
                .orElseThrow();
    }

    private UserPrincipal userOf(String email) {
        return UserPrincipal.from(userRepository.findByEmail(email).orElseThrow());
    }
}
