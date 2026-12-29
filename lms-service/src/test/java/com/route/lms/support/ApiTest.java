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
}
