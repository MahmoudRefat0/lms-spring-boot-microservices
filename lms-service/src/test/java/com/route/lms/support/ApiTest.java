package com.route.lms.support;

import com.jayway.jsonpath.JsonPath;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class of tests that call the API against the real database, with the users of DevDataSeeder.
 * Every test is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTest {

    protected static final String ADMIN = "admin@route.dev";
    protected static final String MONA = "mona@route.dev";
    protected static final String KARIM = "karim@route.dev";
    protected static final String AHMED = "ahmed@route.dev";
    protected static final String SARA = "sara@route.dev";

    protected static final String JAVA = "Java Fundamentals";
    protected static final String SPRING = "Spring Boot Essentials";

    protected static final String PAST = "2026-01-01T00:00:00Z";
    protected static final String FUTURE = "2099-01-01T00:00:00Z";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected CourseRepository courseRepository;

    protected ResultActions send(MockHttpServletRequestBuilder request, String email) throws Exception {
        return send(request, email, null);
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String email, String json) throws Exception {
        request.with(user(UserPrincipal.from(userRepository.findByEmail(email).orElseThrow())));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    protected int idOf(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
    }

    protected Long courseId(String title) {
        return courseRepository.findAll().stream()
                .filter(course -> course.getTitle().equals(title))
                .map(Course::getId)
                .findFirst()
                .orElseThrow();
    }

    protected int openCohort(String course, int capacity) throws Exception {
        return idOf(postCohort(course, "2027-02-01", "2027-03-01", capacity, ADMIN)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("OPEN")));
    }

    protected ResultActions postCohort(String course, String start, String end, int capacity, String email)
            throws Exception {
        return send(post("/api/v1/admin/cohorts"), email, """
                {"courseId": %d, "name": "Test cohort", "startDate": "%s", "endDate": "%s", "capacity": %d}"""
                .formatted(courseId(course), start, end, capacity));
    }

    protected ResultActions changeStatus(int cohort, String status) throws Exception {
        return send(patch("/api/v1/admin/cohorts/{id}/status", cohort), ADMIN, """
                {"status": "%s"}""".formatted(status));
    }

    protected ResultActions enroll(int cohort, String email) throws Exception {
        return send(post("/api/v1/cohorts/{id}/enrollments", cohort), email);
    }

    protected ResultActions postAssignment(int cohort, String dueAt, String policy, String penalty, String email)
            throws Exception {
        return send(post("/api/v1/cohorts/{id}/assignments", cohort), email, """
                {"title": "Homework", "description": "Write a class", "maxScore": 100, "dueAt": "%s",
                 "latePolicy": "%s", "penaltyPercent": %s}""".formatted(dueAt, policy, penalty));
    }

    protected ResultActions submit(int assignment, String email) throws Exception {
        return send(post("/api/v1/assignments/{id}/submissions", assignment), email, """
                {"content": "https://github.com/example/homework"}""");
    }

    protected ResultActions grade(int submission, String score, String email) throws Exception {
        return send(put("/api/v1/submissions/{id}/grade", submission), email, """
                {"score": %s, "feedback": "Good work"}""".formatted(score));
    }

    protected void expectConflict(ResultActions response, String code) throws Exception {
        response.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(code));
    }
}
