package com.route.lms.course.controller;

import com.route.lms.course.service.CourseService;
import com.route.lms.security.AppUserDetailsService;
import com.route.lms.security.JwtService;
import com.route.lms.security.SecurityConfig;
import com.route.lms.security.SecurityErrorHandler;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Loads only the web layer: no database and no real service.
 */
@WebMvcTest(CourseController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, JwtService.class})
class CourseControllerTest {

    private static final String VALID_BODY = """
            {"title": "Java", "description": "Learn Java", "level": "BEGINNER", "tags": ["java"]}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private AppUserDetailsService userDetailsService;

    @Test
    void invalidBodyGets400() throws Exception {
        mockMvc.perform(post("/api/v1/courses").with(user(principal(Role.INSTRUCTOR)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "J", "description": ""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists())
                .andExpect(jsonPath("$.fieldErrors.level").exists());
        verifyNoInteractions(courseService);
    }

    @Test
    void missingTokenGets401() throws Exception {
        mockMvc.perform(post("/api/v1/courses").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        verifyNoInteractions(courseService);
    }

    @Test
    void studentGets403() throws Exception {
        mockMvc.perform(post("/api/v1/courses").with(user(principal(Role.STUDENT)))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        verifyNoInteractions(courseService);
    }

    @Test
    void invalidQueryParametersGet400() throws Exception {
        mockMvc.perform(get("/api/v1/courses?size=51&sort=price").with(user(principal(Role.STUDENT))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").exists())
                .andExpect(jsonPath("$.fieldErrors.sort").value("must be title or newest"));
        mockMvc.perform(get("/api/v1/courses?level=EXPERT").with(user(principal(Role.STUDENT))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.level").value("has an invalid value"));
    }

    private UserPrincipal principal(Role role) {
        return new UserPrincipal(1L, "user@example.com", "hash", role);
    }
}
