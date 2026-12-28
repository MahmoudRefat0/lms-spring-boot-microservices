package com.route.lms.course;

import com.jayway.jsonpath.JsonPath;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs against the real database with the users of DevDataSeeder. Every test is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseCatalogFlowTest {

    private static final String OWNER = "mona@route.dev";
    private static final String OTHER_INSTRUCTOR = "karim@route.dev";
    private static final String ADMIN = "admin@route.dev";
    private static final String STUDENT = "ahmed@route.dev";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void courseLifeCycle() throws Exception {
        int id = createCourse("Zebra 100% Testing");

        // A draft has no lessons yet, and it is not in the public list.
        send(patch("/api/v1/courses/{id}/publish", id), OWNER, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_HAS_NO_LESSONS"));
        send(patch("/api/v1/courses/{id}/archive", id), OWNER, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_NOT_PUBLISHED"));
        search("zebra").andExpect(jsonPath("$.totalItems").value(0));

        send(post("/api/v1/courses/{id}/lessons", id), OWNER, lessonBody(1)).andExpect(status().isCreated());
        send(post("/api/v1/courses/{id}/lessons", id), OWNER, lessonBody(1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LESSON_ORDER_EXISTS"));

        send(patch("/api/v1/courses/{id}/publish", id), OWNER, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        send(patch("/api/v1/courses/{id}/publish", id), OWNER, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_NOT_DRAFT"));
        search("ZEBRA").andExpect(jsonPath("$.items[*].id", contains(id)));

        send(patch("/api/v1/courses/{id}/archive", id), ADMIN, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        send(put("/api/v1/courses/{id}", id), OWNER, courseBody("Zebra Changed", "null"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_ARCHIVED"));
        search("zebra").andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void onlyTheOwnerOrAnAdminCanUpdate() throws Exception {
        int id = createCourse("Zebra Ownership");

        send(put("/api/v1/courses/{id}", id), OTHER_INSTRUCTOR, courseBody("Stolen", "null"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        send(put("/api/v1/courses/{id}", id), ADMIN, courseBody("Zebra By Admin", "null"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Zebra By Admin"));
    }

    @Test
    void duplicateTitleAndSelfPrerequisiteAreRejected() throws Exception {
        int id = createCourse("Zebra Rules");

        send(post("/api/v1/courses"), OWNER, courseBody("Zebra Rules", "null"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_TITLE_EXISTS"));
        send(put("/api/v1/courses/{id}", id), OWNER, courseBody("Zebra Rules", String.valueOf(id)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_PREREQUISITE"));
    }

    @Test
    void listFiltersSortsAndPages() throws Exception {
        for (String title : new String[]{"Zebra B", "Zebra A", "Zebra C"}) {
            int id = createCourse(title);
            send(post("/api/v1/courses/{id}/lessons", id), OWNER, lessonBody(1)).andExpect(status().isCreated());
            send(patch("/api/v1/courses/{id}/publish", id), OWNER, null).andExpect(status().isOk());
        }

        send(get("/api/v1/courses?q=zebra&tag=ZEBRA-TAG&level=ADVANCED&sort=title&page=0&size=2"), STUDENT, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title", contains("Zebra A", "Zebra B")))
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        send(get("/api/v1/courses?q=zebra&sort=newest"), STUDENT, null)
                .andExpect(jsonPath("$.items[*].title", contains("Zebra C", "Zebra A", "Zebra B")))
                .andExpect(jsonPath("$.size").value(10));
        send(get("/api/v1/courses?q=zebra&level=BEGINNER"), STUDENT, null)
                .andExpect(jsonPath("$.items", hasSize(0)));
        // % is a normal character here, not a wildcard.
        search("zebra%25").andExpect(jsonPath("$.totalItems").value(0));
    }

    private int createCourse(String title) throws Exception {
        String response = send(post("/api/v1/courses"), OWNER, courseBody(title, "null"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.instructorName").value("Mona Adel"))
                .andExpect(jsonPath("$.tags", contains("java", "zebra-tag")))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions search(String encodedText) throws Exception {
        return mockMvc.perform(get(URI.create("/api/v1/courses?q=" + encodedText))
                .with(user(UserPrincipal.from(userRepository.findByEmail(STUDENT).orElseThrow()))));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String email, String body) throws Exception {
        request.with(user(UserPrincipal.from(userRepository.findByEmail(email).orElseThrow())));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private String courseBody(String title, String prerequisiteId) {
        return """
                {"title": "%s", "description": "About zebras", "level": "ADVANCED",
                 "prerequisiteId": %s, "tags": ["Java", " Zebra-Tag "]}""".formatted(title, prerequisiteId);
    }

    private String lessonBody(int orderIndex) {
        return """
                {"title": "Stripes", "content": "Zebras have stripes", "orderIndex": %d, "durationMinutes": 10}"""
                .formatted(orderIndex);
    }
}
